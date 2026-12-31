defmodule Lunchquest.HomeScreen do
  @moduledoc "What a signed-in user sees: a Lunchbox tab (foods from the API) and a Quests tab (local progress)."
  use Mob.Screen

  import Mob.Socket, only: [assign: 2, start_async: 3, reset_to: 4]

  alias Lunchquest.{Progress, Session}

  @reminder_id "lunch_reminder"

  @impl true
  def mount(_params, _session, socket) do
    %{"id" => user_id, "email" => email} = Session.get()

    socket =
      assign(socket,
        user_id: user_id,
        email: email,
        confirm_delete: false,
        tab: "lunchbox",
        foods: :loading,
        loading: false,
        draft: "",
        busy: MapSet.new(),
        notice: nil,
        celebration: [],
        progress: Mob.State.get({:progress, user_id}, Progress.new()),
        reminder: Mob.State.get(:reminder, false)
      )

    Mob.Device.subscribe([:app])
    {:ok, socket |> schedule_reminder() |> load()}
  end

  @impl true
  def handle_info({:change, :tab, tab}, socket) do
    socket = assign(socket, tab: tab, notice: nil)
    {:noreply, if(tab == "lunchbox", do: load(socket), else: socket)}
  end

  # The user may have changed their lunchbox on another phone meanwhile.
  def handle_info({:mob_device, :will_enter_foreground}, socket),
    do: {:noreply, socket |> schedule_reminder() |> load()}

  def handle_info({:change, :draft, text}, socket), do: {:noreply, assign(socket, draft: text)}
  def handle_info({:tap, :reload}, socket), do: {:noreply, load(socket)}
  def handle_info({:tap, :add}, socket), do: {:noreply, add(socket)}
  def handle_info({:submit, :add}, socket), do: {:noreply, add(socket)}

  def handle_info({:tap, {:set_status, id, status}}, socket) do
    {:noreply, run(socket, {:set_status, id, status}, fn -> api().set_status(id, status) end)}
  end

  def handle_info({:tap, {:delete, id}}, socket) do
    {:noreply, run(socket, {:delete, id}, fn -> api().delete_food(id) end)}
  end

  def handle_info({:tap, :sign_out}, socket),
    do: {:noreply, run(socket, :sign_out, fn -> api().sign_out() end)}

  def handle_info({:tap, :sign_out_everywhere}, socket),
    do: {:noreply, run(socket, :sign_out_everywhere, fn -> api().sign_out_everywhere() end)}

  def handle_info({:tap, {:confirm_delete, on?}}, socket),
    do: {:noreply, assign(socket, confirm_delete: on?)}

  def handle_info({:tap, :delete_account}, socket),
    do: {:noreply, run(socket, :delete_account, fn -> api().delete_account() end)}

  def handle_info({event, :celebrated}, socket) when event in [:tap, :dismiss],
    do: {:noreply, assign(socket, celebration: [])}

  def handle_info({:change, :reminder, true}, socket),
    do: {:noreply, Mob.Permissions.request(socket, :notifications)}

  def handle_info({:change, :reminder, false}, socket),
    do: {:noreply, socket |> MobNotify.cancel(@reminder_id) |> save_reminder(false)}

  def handle_info({:permission, :notifications, :granted}, socket),
    do: {:noreply, socket |> save_reminder(true) |> schedule_reminder()}

  def handle_info({:permission, :notifications, _denied}, socket) do
    {:noreply,
     socket
     |> save_reminder(false)
     |> assign(notice: "Turn on notifications in Settings to get reminders.")}
  end

  def handle_info(_message, socket), do: {:noreply, socket}

  # Signing out always works on this phone, even when the server can't be told.
  @impl true
  def handle_async(:sign_out, _result, socket), do: {:noreply, leave(socket, nil)}

  def handle_async(:sign_out_everywhere, {:ok, :ok}, socket),
    do: {:noreply, leave(socket, "You are signed out on all devices.")}

  def handle_async(:delete_account, {:ok, :ok}, socket) do
    Mob.State.delete({:progress, socket.assigns.user_id})
    {:noreply, leave(socket, "Your account and foods are deleted.")}
  end

  def handle_async(_name, {:ok, {:error, :unauthorized}}, socket),
    do: {:noreply, leave(socket, "Please sign in again.")}

  def handle_async(:load, result, socket) do
    socket = assign(socket, loading: false)

    case result do
      {:ok, {:ok, foods}} -> {:noreply, assign(socket, foods: foods)}
      {:ok, {:error, message}} -> {:noreply, load_failed(socket, message)}
      {:exit, _reason} -> {:noreply, load_failed(socket, "Something went wrong.")}
    end
  end

  def handle_async(name, result, socket) do
    socket = assign(socket, busy: MapSet.delete(socket.assigns.busy, name))
    socket = finish(name, result, socket)
    # A list requested before this change may not contain it: ask again.
    {:noreply, if(socket.assigns.loading, do: load(socket), else: socket)}
  end

  defp leave(socket, notice) do
    Session.delete()
    if socket.assigns.reminder, do: MobNotify.cancel(socket, @reminder_id)

    socket
    |> save_reminder(false)
    |> reset_to(Lunchquest.SignInScreen, %{notice: notice}, scope: :all)
  end

  defp load_failed(%{assigns: %{foods: foods}} = socket, message) when is_list(foods),
    do: assign(socket, notice: message)

  defp load_failed(socket, message), do: assign(socket, foods: {:error, message})

  defp finish(:create, {:ok, {:ok, food}}, socket) do
    %{foods: foods, draft: draft} = socket.assigns
    # A reload may have listed the food already, and the user may be typing the next one.
    foods = [food | Enum.reject(foods, &(&1["id"] == food["id"]))]
    draft = if String.trim(draft) == food["name"], do: "", else: draft

    socket |> assign(foods: foods, draft: draft) |> reward(:pack, food)
  end

  defp finish({:set_status, id, status}, {:ok, {:ok, food}}, socket) do
    socket
    |> assign(foods: Enum.map(socket.assigns.foods, &if(&1["id"] == id, do: food, else: &1)))
    |> reward(if(status == "eaten", do: :eat, else: :pack), food)
  end

  defp finish({:delete, id}, {:ok, :ok}, socket),
    do: assign(socket, foods: Enum.reject(socket.assigns.foods, &(&1["id"] == id)))

  defp finish(:create, {:ok, {:error, message}}, socket), do: fail(socket, message)

  # Another phone may have changed or removed that food: show what is really there.
  defp finish(_name, {:ok, {:error, message}}, socket), do: socket |> fail(message) |> load()

  defp finish(_name, {:exit, _reason}, socket),
    do: fail(socket, "Something went wrong. Try again.")

  defp fail(socket, message), do: socket |> haptic(:error) |> assign(notice: message)

  # Keeps showing the current list, if there is one, while the new one loads.
  defp load(%{assigns: %{foods: foods}} = socket) do
    socket
    |> assign(foods: if(is_list(foods), do: foods, else: :loading), loading: true)
    |> start_async(:load, fn -> api().list_foods() end)
  end

  defp add(%{assigns: %{draft: draft, foods: foods}} = socket) when is_list(foods) do
    case String.trim(draft) do
      "" -> socket
      name -> run(socket, :create, fn -> api().create_food(name) end)
    end
  end

  defp add(socket), do: socket

  # A second tap while the first request is in flight is ignored, so XP can't be earned twice.
  defp run(socket, name, fun) do
    if name in socket.assigns.busy do
      socket
    else
      socket
      |> assign(busy: MapSet.put(socket.assigns.busy, name), notice: nil)
      |> start_async(name, fun)
    end
  end

  defp reward(socket, action, food) do
    before = socket.assigns.progress
    {progress, celebration} = Progress.record(before, action, food["name"], today())
    Mob.State.put({:progress, socket.assigns.user_id}, progress)
    gained = progress.xp - before.xp

    socket
    |> haptic(if(celebration == [], do: :light, else: :success))
    |> assign(
      progress: progress,
      celebration: socket.assigns.celebration ++ celebration,
      notice: if(gained > 0, do: "+#{gained} XP  #{emoji(food["name"])}")
    )
    |> schedule_reminder()
  end

  defp save_reminder(socket, on?) do
    Mob.State.put(:reminder, on?)
    assign(socket, reminder: on?)
  end

  # At most one reminder is pending, for noon tomorrow: someone who stops opening
  # the app hears from it once, not every day.
  defp schedule_reminder(%{assigns: %{reminder: true}} = socket) do
    tomorrow = today() |> Date.add(1) |> Date.to_erl()
    # Not "so many seconds from now": the clocks may change before then.
    [noon | _] = :calendar.local_time_to_universal_time_dst({tomorrow, {12, 0, 0}})

    MobNotify.schedule(socket,
      id: @reminder_id,
      title: "Lunch o'clock 🍱",
      body: "What's in the box today? Three new quests are ready.",
      at: noon |> NaiveDateTime.from_erl!() |> DateTime.from_naive!("Etc/UTC")
    )
  end

  defp schedule_reminder(socket), do: socket

  defp today, do: Date.from_erl!(:erlang.date())

  # Swapped in tests: there is no server and no native haptics on the host.
  defp api, do: Application.get_env(:lunchquest, :api, Lunchquest.Api)

  defp haptic(socket, type),
    do: Application.get_env(:lunchquest, :haptic, &Mob.Haptic.trigger/2).(socket, type)

  @impl true
  def render(assigns) do
    tabs = [
      %{id: "lunchbox", label: "Lunchbox", icon: "home"},
      %{id: "quests", label: "Quests", icon: "star"}
    ]

    ~MOB"""
    <TabBar tabs={tabs} active={@tab} on_tab_select={{self(), :tab}}>
      {lunchbox(assigns)}
      {quests(assigns)}
    </TabBar>
    """
  end

  # The input row has a fixed height: on iOS a weighted child also fills vertically.
  defp lunchbox(assigns) do
    ~MOB"""
    <Column
      fill_width={true}
      fill_height={true}
      background={:background}
      padding={:space_md}
      gap={12}
    >
      {header(@progress)}
      <Row fill_width={true} height={72} ios={%{height: 52}} gap={8}>
        <TextField
          id="draft"
          value={@draft}
          placeholder="What's for lunch?"
          autocapitalize={:none}
          max_length={60}
          on_change={{self(), :draft}}
          on_submit={{self(), :add}}
          weight={1}
        />
        <Button
          text={if :create in @busy, do: "…", else: "Pack"}
          fill_width={false}
          on_tap={{self(), :add}}
        />
      </Row>
      <Text :if={@notice != nil} text={@notice} text_color={:primary} font_weight="semibold" />
      {food_list(@foods, @busy)}
      {celebration(@celebration)}
    </Column>
    """
  end

  defp header(progress) do
    level = Progress.level(progress)

    ~MOB"""
    <Column fill_width={true} gap={8}>
      <Row fill_width={true}>
        <Text text={"Level #{level.number}"} text_size={:"2xl"} font_weight="bold" />
        <Spacer />
        <Text
          text={"🔥 #{Progress.streak(progress, today())}"}
          text_size={:"2xl"}
          font_weight="bold"
        />
      </Row>
      <Progress value={level.xp / level.needed} />
      <Text
        text={"#{level.needed - level.xp} XP to level #{level.number + 1}"}
        text_size={:sm}
        text_color={:muted}
      />
    </Column>
    """
  end

  defp food_list(:loading, _busy) do
    ~MOB(<Text text="Opening your lunchbox…" text_color={:muted} />)
  end

  defp food_list({:error, message}, _busy) do
    ~MOB"""
    <Column fill_width={true} gap={12}>
      <Text text={message} text_color={:error} />
      <Button text="Try again" on_tap={{self(), :reload}} />
    </Column>
    """
  end

  defp food_list([], _busy) do
    ~MOB(<Text text="Your lunchbox is empty. Pack your first food for 10 XP." text_color={:muted} />)
  end

  # Android keeps its first visible row in place when rows are inserted above it, which
  # hid a newly packed food. The "top" spacer is that row, so new foods appear below it.
  defp food_list(foods, busy) do
    {eaten, packed} = Enum.split_with(foods, &(&1["status"] == "eaten"))
    foods = Enum.sort_by(packed, & &1["id"], :desc) ++ Enum.sort_by(eaten, & &1["id"], :desc)

    ~MOB"""
    <LazyList id="foods" weight={1}>
      <Spacer id="top" size={1} />
      {Enum.map(foods, &food_row(&1, busy))}
      <Spacer size={tab_bar_room()} />
    </LazyList>
    """
  end

  defp food_row(%{"id" => id, "name" => name, "status" => status}, busy) do
    {label, next} = if status == "eaten", do: {"Repack", "packed"}, else: {"Eat", "eaten"}
    label = if {:set_status, id, next} in busy, do: "…", else: label
    color = if status == "eaten", do: :muted, else: :on_surface

    ~MOB"""
    <Column id={id} fill_width={true} padding_bottom={8}>
      <Box background={:surface} corner_radius={:radius_lg} padding={12}>
        <Row fill_width={true} gap={8}>
          <Text text={emoji(name)} text_size={:"2xl"} />
          <Column weight={1}>
            <Text text={name} text_color={color} font_weight="semibold" max_lines={2} />
            <Text text={status} text_size={:sm} text_color={:muted} />
          </Column>
          <Button
            text={label}
            fill_width={false}
            padding={10}
            on_tap={{self(), {:set_status, id, next}}}
          />
          <Button
            text="✕"
            fill_width={false}
            padding={10}
            background={:surface}
            text_color={:muted}
            accessibility_label={"Remove #{name}"}
            on_tap={{self(), {:delete, id}}}
          />
        </Row>
      </Box>
    </Column>
    """
  end

  defp celebration([]), do: []

  defp celebration(lines) do
    ~MOB"""
    <Sheet id="celebration" detents={[:content]} on_dismiss={{self(), :celebrated}}>
      <Column fill_width={true} padding={:space_lg} gap={16}>
        <Text text="🎉 Nice work!" text_size={:"3xl"} font_weight="bold" />
        <Text :for={line <- lines} text={line} text_size={:lg} />
        <Button text="Keep going" on_tap={{self(), :celebrated}} />
      </Column>
    </Sheet>
    """
  end

  defp quests(assigns) do
    ~MOB"""
    <Scroll background={:background}>
      <Column fill_width={true} padding={:space_md} gap={16}>
        {header(@progress)}
        <Text text="Today's quests" text_size={:xl} font_weight="bold" />
        {Enum.map(Progress.quests(@progress, today()), &quest_row/1)}
        <Text text="Badges" text_size={:xl} font_weight="bold" />
        {Enum.map(Progress.badges(@progress), &badge_row/1)}
        <Text
          text="Miss a day? Your streak survives one rest day."
          text_size={:sm}
          text_color={:muted}
        />
        <Toggle
          value={@reminder}
          label="Remind me tomorrow at noon"
          text="Remind me tomorrow at noon"
          on_change={{self(), :reminder}}
        />
        <Text :if={@notice != nil} text={@notice} text_size={:sm} text_color={:muted} />
        {account(@email, @confirm_delete)}
        <Spacer size={tab_bar_room()} />
      </Column>
    </Scroll>
    """
  end

  defp account(email, confirm_delete) do
    ~MOB"""
    <Column fill_width={true} gap={8}>
      <Text text="Account" text_size={:xl} font_weight="bold" />
      <Text text={email} text_color={:muted} />
      <Button text="Sign out" on_tap={{self(), :sign_out}} />
      <Button
        text="Sign out on all devices"
        background={:background}
        text_color={:primary}
        on_tap={{self(), :sign_out_everywhere}}
      />
      {delete_account(confirm_delete)}
    </Column>
    """
  end

  defp delete_account(false) do
    ~MOB"""
    <Button
      text="Delete account"
      background={:background}
      text_color={:error}
      on_tap={{self(), {:confirm_delete, true}}}
    />
    """
  end

  defp delete_account(true) do
    ~MOB"""
    <Column fill_width={true} gap={8}>
      <Text text="Delete your account, foods and progress for good?" text_color={:error} />
      <Button text="Delete forever" background={:error} on_tap={{self(), :delete_account}} />
      <Button text="Keep my account" on_tap={{self(), {:confirm_delete, false}}} />
    </Column>
    """
  end

  # iOS draws the tab bar over the content, so the last row needs room to scroll clear of it.
  defp tab_bar_room, do: 96

  defp quest_row(quest) do
    status = if quest.done >= quest.goal, do: "✅", else: "#{quest.done}/#{quest.goal}"

    ~MOB"""
    <Box background={:surface} corner_radius={:radius_lg} padding={12}>
      <Column fill_width={true} gap={8}>
        <Row fill_width={true}>
          <Text text={quest.title} font_weight="semibold" weight={1} />
          <Text text={"+#{quest.xp} XP  #{status}"} text_color={:muted} />
        </Row>
        <Progress value={quest.done / quest.goal} />
      </Column>
    </Box>
    """
  end

  defp badge_row(badge) do
    {icon, color} = if badge.earned, do: {badge.icon, :on_surface}, else: {"🔒", :muted}
    ~MOB(<Text text={"#{icon}  #{badge.title}"} text_color={color} />)
  end

  @emoji [
    {~w(apple), "🍎"},
    {~w(banana), "🍌"},
    {~w(egg), "🥚"},
    {~w(rice sushi onigiri), "🍙"},
    {~w(sandwich toast bread), "🥪"},
    {~w(salad veg broccoli), "🥗"},
    {~w(noodle ramen pasta soup), "🍜"},
    {~w(chicken meat), "🍗"},
    {~w(cookie cake), "🍪"}
  ]

  defp emoji(name) do
    name = String.downcase(name)

    Enum.find_value(@emoji, "🍱", fn {words, emoji} ->
      if String.contains?(name, words), do: emoji
    end)
  end
end
