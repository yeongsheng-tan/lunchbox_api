# End-to-end test: drives the running app on a simulator or emulator against the local API.
#
#     mix run --no-start e2e/account_flow.exs ios|android [device id]
#
# With several devices running, pass the id from `mix mob.devices`.
#
# The steps in run/2 tell what a user can rely on. Reads the emails from the API's dev mailbox,
# restarts the app three times and deletes its account again. Exits with 1 on failure.

defmodule E2E do
  alias Lunchquest.{HomeScreen, SignInScreen}

  @app_id "com.lunchquest.app"

  def run(platform, device) do
    node = connect(platform, device)
    Process.put(:node, node)

    # Never run this against production: it creates and deletes an account.
    url = :rpc.call(node, Application, :get_env, [:lunchquest, :api_url])

    url in [nil, ""] ||
      abort("the app points at #{url}. Deploy it without LUNCHBOX_API_URL first.")

    screen() == SignInScreen || abort("sign out in the app first")

    email = "e2e-#{platform}-#{System.os_time(:second)}@example.com"

    # An aborted run may have left the app waiting for a code.
    tap(:start_over)

    # Until the database is repaired below, everything has to work without it.
    step("a damaged database doesn't keep the app from opening", fn ->
      damaged = String.duplicate("damaged", 1000)
      remove_database()
      :ok = :rpc.call(node, File, :write, [database(), damaged])
      reopen(platform, device)

      # iOS can be reached before the app has tried the database, which takes seconds to fail.
      gave_up? = fn ->
        apps = :rpc.call(node, Application, :started_applications, [])
        List.keymember?(apps, :ecto_sqlite3, 0) and repo() == nil
      end

      until(fn -> screen() == SignInScreen end) and until(gave_up?, 75) and
        :rpc.call(node, File, :read, [database()]) == {:ok, damaged}
    end)

    step("a refused email isn't claimed as sent, also not by a reopened app", fn ->
      type(:email, "nope")
      tap(:go)
      refused? = until(fn -> assigns().error =~ "must be an email address" end)
      reopen(platform, device)
      refused? and until(fn -> screen() == SignInScreen and assigns().pending == nil end)
    end)

    step("entering an email asks for the link or code", fn ->
      type(:email, email)
      tap(:go)
      until(fn -> assigns().pending["email"] == email end)
    end)

    [first] = codes(email, 1)

    step("a wrong code is refused", fn ->
      type(:code, "AAAA-AAAA")
      tap(:go)
      until(fn -> assigns().error =~ "Code is wrong" end)
    end)

    step("the emailed link opens an empty lunchbox", fn ->
      open_link(platform, device, "lunchquest://sign-in##{first}")
      until(fn -> screen() == HomeScreen and assigns().foods == [] end)
    end)

    step("a packed food is saved, and eating it earns XP", fn ->
      # Spaces around it go, also wide ones.
      type(:draft, "\u3000牛肉 ramen ")
      tap(:add)
      until(fn -> match?([%{"name" => "牛肉 ramen", "status" => "packed"}], assigns().foods) end)
      [%{"id" => id}] = assigns().foods
      xp = assigns().progress.xp
      tap({:set_status, id, "eaten"})
      until(fn -> assigns().progress.xp > xp and hd(assigns().foods)["status"] == "eaten" end)
    end)

    step("reopening the app keeps the user signed in, with their foods and XP", fn ->
      xp = assigns().progress.xp
      remove_database()
      reopen(platform, device)

      until(fn ->
        screen() == HomeScreen and assigns().progress.xp == xp and
          match?([%{"name" => "牛肉 ramen", "status" => "eaten"}], assigns().foods)
      end)
    end)

    step("the database is created again, with all its tables and nothing in them", fn ->
      until(fn -> query("SELECT count(*) FROM schema_migrations") == [[2]] end) and
        query("SELECT count(*) FROM rounds") == [[0]] and
        query("SELECT count(*) FROM mob_screen_states") == [[0]] and
        query("PRAGMA integrity_check") == [["ok"]]
    end)

    step("signing out leads to the sign-in screen", fn ->
      tap(:sign_out)
      until(fn -> screen() == SignInScreen end)
    end)

    step("the same email leads back to the same lunchbox, with a typed code", fn ->
      type(:email, email)
      tap(:go)
      until(fn -> assigns().pending["email"] == email end)
      [second] = codes(email, 2) -- [first]
      Process.put(:second, second)
      type(:code, second)
      tap(:go)
      until(fn -> screen() == HomeScreen and match?([_], assigns().foods) end)
    end)

    step("signing out on all devices leads to the sign-in screen", fn ->
      tap(:sign_out_everywhere)
      until(fn -> screen() == SignInScreen and assigns().notice =~ "all devices" end)
    end)

    step("the third email signs in again", fn ->
      type(:email, email)
      tap(:go)
      until(fn -> assigns().pending["email"] == email end)
      type(:code, hd(codes(email, 3) -- [first, Process.get(:second)]))
      tap(:go)
      until(fn -> screen() == HomeScreen end)
    end)

    step("the account can be deleted", fn ->
      tap({:confirm_delete, true})
      tap(:delete_account)
      until(fn -> screen() == SignInScreen and assigns().notice =~ "deleted" end)
    end)

    step("the app still stores nothing in the database", fn ->
      query("SELECT count(*) FROM rounds") == [[0]] and
        query("SELECT count(*) FROM mob_screen_states") == [[0]]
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

  # Closes the app and starts it again, as `mix mob.deploy` does.
  defp reopen(platform, device) do
    node = Process.get(:node)
    {:ok, names} = :erl_epmd.names({127, 0, 0, 1})
    [name | _] = String.split("#{node}", "@")
    {_, port} = List.keyfind(names, to_charlist(name), 0)
    # When none was named and several are running, the connected app's own device.
    own = name |> String.replace_prefix("lunchquest_#{platform}_", "") |> String.replace("_", "-")
    device = if device == "", do: own, else: device
    old = :rpc.call(node, :os, :getpid, [])
    Node.disconnect(node)
    restart(platform, device, port)

    restarted? = fn ->
      pid = Node.connect(node) == true and :rpc.call(node, :os, :getpid, [])
      is_list(pid) and pid != old
    end

    # Up to 30 seconds: a cold start on a busy machine is slow.
    until(restarted?, 150) || abort("the app didn't restart")
  end

  defp restart("ios", device, port) do
    launch = ["simctl", "launch", "--terminate-running-process", simulator(device), @app_id]
    {_, 0} = System.cmd("xcrun", launch, env: [{"SIMCTL_CHILD_MOB_DIST_PORT", "#{port}"}])
  end

  defp restart("android", device, port) do
    {devices, 0} = System.cmd("adb", ["devices"])
    [serial | _] = Regex.run(~r/^#{device}\S*(?=\tdevice$)/m, devices)
    MobDev.Discovery.Android.restart_app(serial, @app_id, ".MainActivity", dist_port: port)
  end

  defp simulator(device) do
    {booted, 0} = System.cmd("xcrun", ["simctl", "list", "devices", "booted"])
    [id | _] = Regex.run(~r/#{device}[0-9A-F-]*(?=\) \(Booted)/i, booted)
    id
  end

  defp database, do: Path.join(:rpc.call(Process.get(:node), Mob, :data_dir, []), "app.db")
  defp repo, do: :rpc.call(Process.get(:node), Process, :whereis, [Lunchquest.Repo])

  # Nothing is lost: the app stores nothing in it.
  defp remove_database do
    for suffix <- ["", "-wal", "-shm"],
        do: :rpc.call(Process.get(:node), File, :rm, [database() <> suffix])
  end

  defp query(sql) do
    args = [sql, [], [log: false]]
    with {:ok, result} <- :rpc.call(Process.get(:node), Lunchquest.Repo, :query, args), do: result.rows
  end

  # Through the operating system, like a tap in the browser.
  defp open_link("ios", device, url) do
    id = simulator(device)

    # Answers "Open in Lunchquest?" in advance: nobody is there to tap it.
    approval = ["com.apple.CoreSimulator.CoreSimulatorBridge-->lunchquest", @app_id]
    domain = "com.apple.launchservices.schemeapproval"
    System.cmd("xcrun", ["simctl", "spawn", id, "defaults", "write", domain | approval])
    System.cmd("xcrun", ["simctl", "openurl", id, url])
  end

  defp open_link("android", device, url) do
    target = if device == "", do: [], else: ["-s", device]
    view = ["shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", "'#{url}'"]
    System.cmd("adb", target ++ view)
  end

  # Node names spell the id emulator-5554 as emulator_5554, and have only the start of an iOS id.
  defp node_name(platform, device) do
    device = device |> String.downcase() |> String.replace("-", "_")
    device = if platform == "ios", do: String.slice(device, 0, 8), else: device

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
      else: abort("#{name}\n#{inspect(Map.drop(assigns(), [:pending, :code]), pretty: true)}")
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
    E2E.run(platform, Enum.join(device))

  _ ->
    IO.puts("Usage: mix run --no-start e2e/account_flow.exs ios|android [device id]")
    System.halt(1)
end
