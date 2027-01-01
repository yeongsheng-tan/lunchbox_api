defmodule Lunchquest.BuildSettingsTest do
  @moduledoc "Facts spread over the Elixir, iOS, Android and server files that must agree."
  use ExUnit.Case, async: false

  @app_id "com.lunchquest.app"
  @manifest File.read!("android/app/src/main/AndroidManifest.xml")

  defp mob_config, do: Config.Reader.read!("mob.exs")

  test "the app id is the same everywhere: in the stores it can never change" do
    gradle = File.read!("android/app/build.gradle")
    assert gradle =~ ~s(applicationId "#{@app_id}")
    assert gradle =~ ~s(namespace = '#{@app_id}')
    assert @manifest =~ ~s(package="#{@app_id}")
    assert File.read!("ios/simulator_entitlements.plist") =~ @app_id

    [_, ios] =
      Regex.run(~r/CFBundleIdentifier<.key>\s*<string>(.*?)</, File.read!("ios/Info.plist"))

    assert ios == @app_id
  end

  test "the app, the server, devbox and Gigalixir use the same Elixir" do
    versions =
      for {file, pattern} <- [
            {"mix.exs", ~r/elixir: "~> ([\d.]+)"/},
            {"../../mix.exs", ~r/elixir: "~> ([\d.]+)"/},
            {"../../devbox.jsonc", ~r/elixir_\d+_\d+": "([\d.]+)"/},
            {"../../elixir_buildpack.config", ~r/^elixir_version=([\d.]+)/m}
          ] do
        [_, version] = Regex.run(pattern, File.read!(file))
        {file, version}
      end

    assert [_only] = Enum.uniq_by(versions, fn {_file, version} -> version end)
  end

  test "the README names the tool versions the build uses" do
    devbox = File.read!("../../devbox.jsonc")
    gradle = File.read!("android/app/build.gradle")
    [_, elixir] = Regex.run(~r/elixir_\d+_\d+": "([\d.]+)"/, devbox)
    [_, zig] = Regex.run(~r/"zig": "([\d.]+)"/, devbox)
    [_, java] = Regex.run(~r/"temurin-bin-(\d+)"/, devbox)
    [_, sdk] = Regex.run(~r/compileSdk = (\d+)/, gradle)
    [_, minor] = Regex.run(~r/compileSdkMinor = (\d+)/, gradle)
    [_, ndk] = Regex.run(~r/ndkVersion = '([\d.]+)'/, gradle)
    readme = File.read!("README.md")

    assert readme =~ "brings Elixir #{elixir}, Zig #{zig}, Java #{java} and"
    assert readme =~ "platform #{sdk}.#{minor}, NDK #{ndk} and"
    assert gradle =~ "targetCompatibility JavaVersion.VERSION_#{java}"
  end

  test "Google Play accepts the Android version the app targets" do
    [_, target] = Regex.run(~r/^\s*targetSdk (\d+)/m, File.read!("android/app/build.gradle"))
    # Play's minimum from 2027-08-31.
    assert String.to_integer(target) >= 37
  end

  test "only debug builds may reach the local network, where Android 17 blocks the local API" do
    permission = "android.permission.ACCESS_LOCAL_NETWORK"
    assert File.read!("android/app/src/debug/AndroidManifest.xml") =~ permission
    refute @manifest =~ permission
  end

  test "the server's sign-in page opens links this app is registered for" do
    page = File.read!("../../lib/lunchbox_api_web/controllers/sign_in_controller.ex")
    [_, scheme] = Regex.run(~r{"(\w+)://sign-in#"}, page)
    assert mob_config()[:mob_dev][:url_schemes] == [scheme]
    assert @manifest =~ ~s(android:scheme="#{scheme}")
    # Otherwise Android opens a second copy, which knows nothing of the pending sign-in.
    assert @manifest =~ ~r/^\s*android:launchMode="singleTask"/m
  end

  test "the plugins for reminders and for keeping the session are built in" do
    assert mob_config()[:mob][:plugins] == [:mob_notify, :mob_secure_store]
    # Android would otherwise copy the encrypted session into cloud backups.
    assert @manifest =~ ~s(android:allowBackup="false")
  end

  test "the server is chosen when building: LUNCHBOX_API_URL, or else the local API" do
    old = System.get_env("LUNCHBOX_API_URL")
    on_exit(fn -> System.put_env(%{"LUNCHBOX_API_URL" => old}) end)
    read = fn -> Config.Reader.read!("config/runtime.exs")[:lunchquest][:api_url] end

    System.put_env("LUNCHBOX_API_URL", "https://lunch.example.com")
    assert read.() == "https://lunch.example.com"
    System.delete_env("LUNCHBOX_API_URL")
    assert read.() == nil
  end

  test "the bundled certificate authorities, which https on Android needs, load" do
    on_exit(fn -> :public_key.cacerts_clear() end)
    assert Mob.Certs.load_cacerts!("priv/cacerts.pem") == :ok
    assert Enum.count_until(:public_key.cacerts_get(), 100) == 100
  end
end
