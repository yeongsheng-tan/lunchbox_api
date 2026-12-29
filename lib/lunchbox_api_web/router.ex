defmodule LunchboxApiWeb.Router do
  use LunchboxApiWeb, :router
  import Plug.BasicAuth
  import LunchboxApiWeb.UserAuth

  pipeline :browser do
    plug(:accepts, ["html"])
    plug(:fetch_session)
    plug(:fetch_live_flash)
    plug(:put_root_layout, {LunchboxApiWeb.LayoutView, :root})
    plug(:protect_from_forgery)
    plug(:put_secure_browser_headers)
  end

  pipeline :api do
    plug(:accepts, ["json"])
  end

  pipeline :user do
    plug(:require_user)
  end

  # Only the dev dashboard and mailbox use this shared login; the API authenticates each user.
  pipeline :dashboard_auth do
    plug(
      :basic_auth,
      username: System.get_env("BASIC_AUTH_USERNAME") || "specialUserName",
      password: System.get_env("BASIC_AUTH_PASSWORD") || "superSecretPassword"
    )
  end

  scope "/", LunchboxApiWeb do
    pipe_through([:browser])
    live("/", PageLive, :index)
    get("/favicon.ico", PageController, :favicon)
  end

  scope "/api/v1", LunchboxApiWeb do
    pipe_through([:api])
    post("/users", AccountController, :register)
    post("/users/verify", AccountController, :verify)
    post("/session", AccountController, :login)
    post("/password/forgot", AccountController, :forgot_password)
    post("/password/reset", AccountController, :reset_password)
  end

  scope "/api/v1", LunchboxApiWeb do
    pipe_through([:api, :user])
    delete("/users/me", AccountController, :delete)
    delete("/session", AccountController, :logout)
    resources("/foods", FoodController, except: [:new, :edit])
    get("/time_now", TimeController, :time_now)
  end

  if Mix.env() in [:dev, :test] do
    import Phoenix.LiveDashboard.Router

    scope "/" do
      pipe_through([:dashboard_auth, :browser])
      live_dashboard("/dashboard", metrics: LunchboxApiWeb.Telemetry)
    end

    # Emails "sent" in dev, also as JSON at /dev/mailbox/json
    scope "/dev" do
      pipe_through([:dashboard_auth])
      forward("/mailbox", Plug.Swoosh.MailboxPreview)
    end
  end
end
