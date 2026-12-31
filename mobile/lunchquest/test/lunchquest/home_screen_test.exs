defmodule Lunchquest.HomeScreenTest do
  # async: false because the screen persists progress in the shared Mob.State.
  use Mob.ScreenCase, async: false

  alias Lunchquest.{HomeScreen, Session, SignInScreen}

  defmodule FakeApi do
    def list_foods do
      with :crash <- Application.get_env(:lunchquest, :fake_foods), do: exit(:crash)
    end

    def create_food("crash"), do: exit(:crash)
    def create_food("boom"), do: {:error, "The lunchbox server answered 500."}
    def create_food(name), do: {:ok, %{"id" => 9, "name" => name, "status" => "packed"}}
    def set_status(id, status), do: {:ok, %{"id" => id, "name" => "Apple", "status" => status}}
    def delete_food(404), do: {:error, "That food was already removed."}
    def delete_food(_id), do: :ok
    def sign_out, do: {:error, "Can't reach the lunchbox server."}
    def sign_out_everywhere, do: Application.get_env(:lunchquest, :fake_everywhere, :ok)
    def delete_account, do: Application.get_env(:lunchquest, :fake_delete, :ok)
  end

  setup do
    test = self()
    start_supervised!(Mob.Device)
    Application.put_env(:lunchquest, :api, FakeApi)

    Application.put_env(:lunchquest, :haptic, fn socket, type ->
      send(test, {:haptic, type})
      socket
    end)

    foods([%{"id" => 1, "name" => "Apple", "status" => "packed"}])
    Mob.State.delete({:progress, 1})
    dir = Path.join(System.tmp_dir!(), "lunchquest_home_#{System.unique_integer([:positive])}")
    Application.put_env(:mob_secure_store, :dir, dir)
    :ok = Session.put(%{"id" => 1, "email" => "a@example.com", "token" => "tok"})
    Mob.State.delete(:reminder)

    on_exit(fn ->
      File.rm_rf!(dir)

      for key <- [:api, :haptic, :fake_foods, :fake_delete, :fake_everywhere],
          do: Application.delete_env(:lunchquest, key)
    end)
  end

  defp foods(foods), do: Application.put_env(:lunchquest, :fake_foods, {:ok, foods})
  defp open, do: HomeScreen |> mount_screen() |> render_async()

  test "shows a loading state, then foods the native layer can draw" do
    view = mount_screen(HomeScreen)
    assert text(view) =~ "Opening your lunchbox"
    view = render_async(view)
    assert text(view) =~ "Apple"
    assert_renderable(view)
  end

  test "the keyboard doesn't start food names with a capital" do
    assert find(open(), :text_field, id: "draft").props.autocapitalize == :none
  end

  test "load failure offers a retry that works" do
    Application.put_env(:lunchquest, :fake_foods, {:error, "Can't reach the lunchbox server."})
    view = open()
    assert text(view) =~ "Can't reach"
    foods([])
    assert view |> render_info({:tap, :reload}) |> render_async() |> text() =~ "lunchbox is empty"
  end

  test "packing a food adds it, clears the field, pays XP, persists it and celebrates" do
    view =
      open()
      |> render_info({:change, :draft, " Ramen "})
      |> render_info({:tap, :add})
      |> render_async()

    assert text(view) =~ "Ramen"
    assert assigns(view).draft == ""
    assert assigns(view).progress.xp >= 40
    assert Mob.State.get({:progress, 1}) == assigns(view).progress
    assert_received {:haptic, :success}
    assert find(view, :sheet)
    refute view |> render_info({:tap, :celebrated}) |> find(:sheet)
  end

  for {typed, packed} <- [{" apple Pie ", "apple Pie"}, {"\u3000午餐 便當 ", "午餐 便當"}] do
    test "#{inspect(typed)} is packed as #{inspect(packed)}" do
      view = open() |> render_info({:change, :draft, unquote(typed)}) |> render_info({:tap, :add})
      assert hd(assigns(render_async(view)).foods)["name"] == unquote(packed)
    end
  end

  test "blank names are ignored; a failed pack keeps the draft and pays nothing" do
    view = open() |> render_info({:change, :draft, "  "}) |> render_info({:tap, :add})
    assert MapSet.size(assigns(view).busy) == 0

    view =
      view
      |> render_info({:change, :draft, "boom"})
      |> render_info({:tap, :add})
      |> render_async()

    assert assigns(view).draft == "boom"
    assert assigns(view).progress.xp == 0
    assert text(view) =~ "answered 500"
    assert_received {:haptic, :error}
  end

  test "the keyboard's return key packs too, but not before the list has loaded" do
    view = HomeScreen |> mount_screen() |> render_info({:change, :draft, "Ramen"})
    assert view |> render_info({:submit, :add}) |> assigns() |> Map.fetch!(:busy) == MapSet.new()
    view = view |> render_async() |> render_info({:submit, :add}) |> render_async()
    assert text(view) =~ "Ramen"
  end

  @tag :capture_log
  test "a crashed request is reported, and the app goes on" do
    view = open() |> render_info({:change, :draft, "crash"}) |> render_info({:tap, :add})
    view = render_async(view)
    assert text(view) =~ "Something went wrong. Try again."
    assert assigns(view).draft == "crash"

    Application.put_env(:lunchquest, :fake_foods, :crash)
    assert text(open()) =~ "Something went wrong."
  end

  test "the reminder is opt-in, asks for permission, and is one notification for noon tomorrow" do
    Lunchquest.FakeNative.install(:ios)
    view = open()
    refute_received {:native, :notify_schedule, _}

    view = render_info(view, {:change, :reminder, true})
    assert_received {:native, :request_permission, [:notifications]}
    refute assigns(view).reminder

    today = Date.from_erl!(:erlang.date())
    view = render_info(view, {:permission, :notifications, :granted})
    assert assigns(view).reminder
    assert_received {:native, :notify_schedule, [json]}
    %{"id" => id, "trigger_at" => at} = json |> IO.iodata_to_binary() |> JSON.decode!()
    {date, time} = :calendar.system_time_to_local_time(at, :second)
    assert time == {12, 0, 0}
    # 2 when midnight passed just now.
    assert Date.diff(Date.from_erl!(date), today) in [1, 2]

    # Opening the app again moves the same reminder instead of adding one.
    open()
    assert_received {:native, :notify_schedule, [json]}
    assert %{"id" => ^id} = json |> IO.iodata_to_binary() |> JSON.decode!()

    view = render_info(view, {:change, :reminder, false})
    refute assigns(view).reminder
    assert_received {:native, :notify_cancel, [^id]}
  end

  test "signing out cancels the reminder" do
    Lunchquest.FakeNative.install(:ios)
    view = open() |> render_info({:permission, :notifications, :granted})
    view |> render_info({:tap, :sign_out}) |> render_async()
    assert_received {:native, :notify_cancel, [_]}
    refute Mob.State.get(:reminder)
  end

  test "messages it doesn't know don't crash the screen" do
    view = open()
    assert view |> render_info(:whatever) |> assigns() == assigns(view)
  end

  test "a double tap on Eat pays once" do
    tap = {:tap, {:set_status, 1, "eaten"}}
    view = open() |> render_info(tap) |> render_info(tap) |> render_async()
    assert assigns(view).progress.eaten == 1
    assert find(view, :button, text: "Repack")
  end

  test "delete removes the food" do
    refute open() |> render_info({:tap, {:delete, 1}}) |> render_async() |> text() =~ "Apple"
  end

  test "denied notification permission leaves the reminder off" do
    view = open() |> render_info({:permission, :notifications, :denied})
    refute assigns(view).reminder
    assert text(view) =~ "Turn on notifications"
  end

  test "coming back to the app shows foods added elsewhere, and keeps the list if that fails" do
    view = open()
    foods([%{"id" => 2, "name" => "Sushi", "status" => "packed"}])
    view = render_info(view, {:mob_device, :will_enter_foreground})
    assert text(view) =~ "Apple"
    view = render_async(view)
    assert text(view) =~ "Sushi"

    Application.put_env(:lunchquest, :fake_foods, {:error, "Can't reach the lunchbox server."})
    view = view |> render_info({:mob_device, :will_enter_foreground}) |> render_async()
    assert text(view) =~ "Sushi"
    assert text(view) =~ "Can't reach"
  end

  test "text typed while a pack is in flight survives, and a reload can't duplicate the food" do
    view = open() |> render_info({:change, :draft, "Ramen"}) |> render_info({:tap, :add})
    view = render_info(view, {:change, :draft, "Sush"})
    foods([%{"id" => 9, "name" => "Ramen", "status" => "packed"}])
    view = view |> render_info({:mob_device, :will_enter_foreground}) |> render_async()
    assert assigns(view).draft == "Sush"
    assert Enum.count(assigns(view).foods, &(&1["id"] == 9)) == 1
  end

  test "a second reward keeps the unread celebration" do
    foods(for id <- 1..2, do: %{"id" => id, "name" => "Apple", "status" => "packed"})
    view = open() |> render_info({:tap, {:set_status, 1, "eaten"}}) |> render_async()
    first = assigns(view).celebration
    assert first != []
    view = view |> render_info({:tap, {:set_status, 2, "eaten"}}) |> render_async()
    assert List.starts_with?(assigns(view).celebration, first)
  end

  test "a food someone else removed disappears after the failed tap, with the reason" do
    foods([%{"id" => 404, "name" => "Ghost", "status" => "packed"}])
    view = open() |> render_info({:tap, {:delete, 404}})
    foods([])
    view = render_async(view)
    refute text(view) =~ "Ghost"
    assert text(view) =~ "already removed"
  end

  test "signing out forgets the token even when the server is unreachable" do
    view = open() |> render_info({:tap, :sign_out}) |> render_async()
    assert navigated_to(view) == SignInScreen
    assert Session.get() == nil
  end

  # Unlike signing out here: someone who lost a phone must know when it didn't work.
  test "signing out everywhere only counts once the server did it" do
    Application.put_env(:lunchquest, :fake_everywhere, {:error, "Can't reach the server."})
    view = open() |> render_info({:tap, :sign_out_everywhere}) |> render_async()
    assert text(view) =~ "Can't reach the server."
    assert navigated_to(view) == nil
    assert Session.get()

    Application.put_env(:lunchquest, :fake_everywhere, :ok)
    view = view |> render_info({:tap, :sign_out_everywhere}) |> render_async()
    assert navigated_to(view) == SignInScreen
    assert Session.get() == nil
  end

  test "a rejected token leads back to sign-in" do
    Application.put_env(:lunchquest, :fake_foods, {:error, :unauthorized})
    assert navigated_to(open()) == SignInScreen
    assert Session.get() == nil
  end

  test "each user has their own progress" do
    open() |> render_info({:tap, {:set_status, 1, "eaten"}}) |> render_async()
    :ok = Session.put(%{"id" => 2, "email" => "b@example.com", "token" => "tok2"})
    assert assigns(open()).progress.xp == 0
    :ok = Session.put(%{"id" => 1, "email" => "a@example.com", "token" => "tok"})
    assert assigns(open()).progress.xp > 0
  end

  test "deleting the account needs a second tap, and a failure keeps the user signed in" do
    view = open() |> render_info({:change, :tab, "quests"})
    refute find(view, :button, text: "Delete forever")
    view = render_info(view, {:tap, {:confirm_delete, true}})
    assert find(view, :button, text: "Delete forever")
    assert_renderable(view)

    Application.put_env(:lunchquest, :fake_delete, {:error, "Can't reach the lunchbox server."})
    view = view |> render_info({:tap, :delete_account}) |> render_async()
    assert navigated_to(view) == nil
    assert Session.get()

    Application.put_env(:lunchquest, :fake_delete, :ok)
    view = view |> render_info({:tap, :delete_account}) |> render_async()
    assert navigated_to(view) == SignInScreen
    assert Session.get() == nil
    assert Mob.State.get({:progress, 1}) == nil
  end
end
