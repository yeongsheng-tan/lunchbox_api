import Config

# Evaluated on the build machine and shipped inside the app: never put a secret here.
config :lunchquest, api_url: System.get_env("LUNCHBOX_API_URL")
