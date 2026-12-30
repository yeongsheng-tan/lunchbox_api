defmodule LunchboxApi.Accounts.CodeEmail do
  @moduledoc "The email that carries a sign-in link and its code."

  # The code goes in the fragment, which browsers don't send: it stays out of server logs.
  def new(address, code) do
    Swoosh.Email.new(
      to: address,
      from: {"Lunchbox", Application.fetch_env!(:lunchbox_api, :mail_from)},
      subject: "Sign in to Lunchbox",
      text_body: """
      Open this link on the phone where you asked to sign in:

      #{LunchboxApiWeb.Endpoint.url()}/sign-in##{code}

      Or type this code in the app:

      #{code}

      Both work once, for 5 minutes, and only on that phone.
      If you didn't ask for this, ignore this email. Never share the code: we won't ask you for it.
      """
    )
  end
end
