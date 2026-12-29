defmodule LunchboxApi.Accounts.CodeEmail do
  @moduledoc "The emails that carry a verification or password reset code."

  def new(address, "verify", code),
    do:
      build(address, "Your Lunchbox code", """
      Enter this code in the app to finish creating your account:

      #{code}

      It works for 15 minutes. If you didn't sign up, ignore this email.
      """)

  def new(address, "reset", code),
    do:
      build(address, "Reset your Lunchbox password", """
      Enter this code in the app to choose a new password:

      #{code}

      It works for 15 minutes. If you didn't ask for this, ignore this email: your password stays the same.
      Never share the code. We won't ask you for it.
      """)

  defp build(address, subject, text) do
    Swoosh.Email.new(
      to: address,
      from: {"Lunchbox", Application.fetch_env!(:lunchbox_api, :mail_from)},
      subject: subject,
      text_body: text
    )
  end
end
