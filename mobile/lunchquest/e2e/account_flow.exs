# End-to-end test: drives the running app on a simulator or emulator against the local API.
#
#     mix run --no-start e2e/account_flow.exs ios|android [device id]
#
# With several devices running, pass the id from `mix mob.devices`.
#
# Signs up, verifies the email, packs and eats a food, signs out, resets the password and
# deletes the account again. Reads codes from the API's dev mailbox. Exits with 1 on failure.

defmodule E2E do
  alias Lunchquest.{HomeScreen, SignInScreen}

  @password "correct horse battery"
  @new_password "another long password"

  def run(platform, device) do
    node = connect(platform, device)
    Process.put(:node, node)

    # Never run this against production: it creates and deletes an account.
    url = :rpc.call(node, Application, :get_env, [:lunchquest, :api_url])

    url in [nil, ""] ||
      abort("the app points at #{url}. Deploy it without LUNCHBOX_API_URL first.")

    screen() == SignInScreen || abort("sign out in the app first")

    email = "e2e-#{platform}-#{System.os_time(:second)}@example.com"

    step("signing up asks for the emailed code", fn ->
      tap({:step, :sign_up})
      type(:email, email)
      type(:password, @password)
      tap(:go)
      until(fn -> assigns().step == :verify end)
    end)

    [verify_code] = codes(email, 1)

    step("a wrong code is refused", fn ->
      type(:code, "AAAA-AAAA")
      tap(:go)
      until(fn -> assigns().error =~ "Code is wrong" end)
    end)

    step("the right code opens an empty lunchbox", fn ->
      type(:code, verify_code)
      tap(:go)
      until(fn -> screen() == HomeScreen and assigns().foods == [] end)
    end)

    step("a packed food is saved, and eating it earns XP", fn ->
      type(:draft, "Ramen")
      tap(:add)
      until(fn -> match?([%{"name" => "Ramen", "status" => "packed"}], assigns().foods) end)
      [%{"id" => id}] = assigns().foods
      xp = assigns().progress.xp
      tap({:set_status, id, "eaten"})
      until(fn -> assigns().progress.xp > xp and hd(assigns().foods)["status"] == "eaten" end)
    end)

    step("signing out leads to the sign-in screen", fn ->
      tap(:sign_out)
      until(fn -> screen() == SignInScreen end)
    end)

    step("a forgotten password can be replaced by email", fn ->
      type(:email, email)
      tap(:forgot)
      until(fn -> assigns().step == :reset end)
      [reset_code] = codes(email, 2) -- [verify_code]
      type(:code, reset_code)
      type(:password, @new_password)
      tap(:go)
      until(fn -> screen() == HomeScreen and match?([_], assigns().foods) end)
    end)

    step("the account can be deleted", fn ->
      tap({:confirm_delete, true})
      tap(:delete_account)
      until(fn -> screen() == SignInScreen and assigns().notice =~ "deleted" end)
    end)

    step("no tap went unhandled", fn -> Mob.Test.dropped_events(node) == %{} end)
    IO.puts("All passed on #{platform}.")
  end

  defp connect(platform, device) do
    {:ok, _} = Node.start(:"e2e_#{platform}@127.0.0.1", :longnames)
    Node.set_cookie(MobDev.DistCookie.for_project!())

    # A freshly deployed app takes a few seconds to show up.
    until(fn -> node_name(platform, device) end) ||
      abort("no running app found. Start a device and run `mix mob.deploy --#{platform}`.")

    node = :"#{node_name(platform, device)}@127.0.0.1"
    until(fn -> Node.connect(node) == true end) || abort("can't connect to #{node}")
    node
  end

  defp node_name(platform, device) do
    with {:ok, names} <- :erl_epmd.names({127, 0, 0, 1}) do
      Enum.find_value(names, fn {name, _port} ->
        if List.starts_with?(name, ~c"lunchquest_#{platform}_#{device}"), do: name
      end)
    end
  end

  defp codes(email, count) do
    until(fn -> length(mailbox(email)) == count end) || abort("the code wasn't emailed")
    mailbox(email)
  end

  defp mailbox(email) do
    {:ok, _} = Application.ensure_all_started(:inets)
    user = System.get_env("BASIC_AUTH_USERNAME") || "specialUserName"
    password = System.get_env("BASIC_AUTH_PASSWORD") || "superSecretPassword"
    auth = String.to_charlist("Basic " <> Base.encode64("#{user}:#{password}"))
    request = {~c"http://127.0.0.1:4000/dev/mailbox/json", [{~c"authorization", auth}]}

    case :httpc.request(:get, request, [], body_format: :binary) do
      {:ok, {{_, 200, _}, _, body}} ->
        for %{"to" => to, "text_body" => text} <- JSON.decode!(body)["data"],
            Enum.any?(to, &(&1 =~ email)),
            do: hd(Regex.run(~r/^[A-Z2-7]{4}-[A-Z2-7]{4}$/m, text))

      _ ->
        abort("can't read http://127.0.0.1:4000/dev/mailbox. Is the local API running?")
    end
  end

  defp step(name, fun) do
    if fun.(),
      do: IO.puts("ok    #{name}"),
      else: abort("#{name}\n#{inspect(Map.drop(assigns(), [:password]), pretty: true)}")
  end

  # Polls for up to 8 seconds. A screen change can make a single look fail, so that counts as "not yet".
  defp until(fun, tries \\ 40) do
    cond do
      attempt(fun) ->
        true

      tries == 0 ->
        false

      true ->
        Process.sleep(200)
        until(fun, tries - 1)
    end
  end

  defp attempt(fun) do
    fun.()
  rescue
    _ in [KeyError, ArgumentError, FunctionClauseError, BadMapError] -> false
  end

  defp abort(message) do
    IO.puts("FAIL  " <> message)
    System.halt(1)
  end

  defp type(field, text), do: Mob.Test.send_message(Process.get(:node), {:change, field, text})
  defp tap(tag), do: Mob.Test.tap(Process.get(:node), tag)
  defp assigns, do: Mob.Test.assigns(Process.get(:node))
  defp screen, do: Mob.Test.screen(Process.get(:node))
end

case System.argv() do
  [platform | device] when platform in ["ios", "android"] and length(device) < 2 ->
    # Node names spell the id emulator-5554 as emulator_5554
    E2E.run(platform, device |> Enum.join() |> String.downcase() |> String.replace("-", "_"))

  _ ->
    IO.puts("Usage: mix run --no-start e2e/account_flow.exs ios|android [device id]")
    System.halt(1)
end
