defmodule Lunchquest.MixProject do
  use Mix.Project

  def project do
    [
      app: :lunchquest,
      version: "0.3.0",
      elixir: "~> 1.20.5",
      start_permanent: false,
      deps: deps(),
      aliases: aliases(),
      test_ignore_filters: [&String.starts_with?(&1, "test/support/")],
      # Only run while starting up on a device. e2e/account_flow.exs covers them, except that
      # https works on Android, which needs a build for production.
      test_coverage: [summary: [threshold: 95], ignore_modules: [Lunchquest.App, :lunchquest]],
      erlc_paths: ["src"],
      erlc_options: [:debug_info]
    ]
  end

  def application do
    [extra_applications: [:logger, :inets, :ssl]]
  end

  defp deps do
    [
      {:mob, "~> 0.9.48"},
      {:mob_dev, "~> 0.7.44", only: :dev, runtime: false},
      {:mob_notify, "~> 0.3"},
      {:mob_secure_store, "~> 0.1"},
      {:ecto_sqlite3, "~> 0.18"},
      # Code quality — Credo + ex_slop (catches AI-generated patterns
      # like blanket rescue, narrator docs, redundant Enum chains, etc).
      {:credo, "~> 1.7", only: [:dev, :test], runtime: false},
      {:ex_slop, "~> 0.4.2", only: [:dev, :test], runtime: false}
    ]
  end

  # Shorthands for the common mob workflows — `mix deploy` is `mix mob.deploy`,
  # etc. Extra args pass through to the underlying task, so `mix deploy
  # --device <udid>` works as expected.
  defp aliases do
    [
      connect: ["mob.connect"],
      deploy: ["mob.deploy"],
      watch: ["mob.watch"],
      icon: ["mob.icon"],
      ios: ["mob.deploy --ios"],
      "ios.native": ["mob.deploy --native --ios"],
      android: ["mob.deploy --android"],
      "android.native": ["mob.deploy --native --android"]
    ]
  end
end
