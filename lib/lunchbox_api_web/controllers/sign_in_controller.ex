defmodule LunchboxApiWeb.SignInController do
  @moduledoc """
  The page behind the emailed link. Mail apps only make https links tappable, so this page
  passes the code on to the app. It never uses the code itself: link scanners open it too.
  """
  use LunchboxApiWeb, :controller

  @script """
  const code = location.hash.slice(1);
  if (/^[A-Z2-7]{4}-[A-Z2-7]{4}$/.test(code)) {
    document.getElementById("open").href = "lunchquest://sign-in#" + code;
    document.getElementById("code").textContent = code;
    document.getElementById("found").hidden = false;
    document.getElementById("missing").hidden = true;
  }
  """

  @page """
  <!DOCTYPE html>
  <html lang="en">
  <head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Sign in to Lunchquest</title>
  <style>
  body { font: 18px/1.5 system-ui, sans-serif; max-width: 26rem; margin: 15vh auto; padding: 0 1.5rem; background: #fff7ed; color: #1c1917 }
  a { display: block; padding: .8rem; border-radius: .8rem; background: #c2410c; color: #fff; text-align: center; font-weight: 600; text-decoration: none }
  strong { font-size: 1.6rem; letter-spacing: .1em }
  </style>
  </head>
  <body>
  <h1>Lunchquest</h1>
  <main id="found" hidden>
  <p><a id="open">Open Lunchquest</a></p>
  <p>Reading this on another device? Type this code in the app:</p>
  <p><strong id="code"></strong></p>
  </main>
  <p id="missing">This sign-in link is incomplete. Copy the whole link from the email, or type its code in the app.</p>
  <script>#{@script}</script>
  </body>
  </html>
  """

  @policy Enum.join(
            [
              "default-src 'none'",
              "style-src 'unsafe-inline'",
              "script-src 'sha256-#{Base.encode64(:crypto.hash(:sha256, @script))}'",
              "base-uri 'none'",
              "form-action 'none'",
              "frame-ancestors 'none'"
            ],
            "; "
          )

  def show(conn, _params) do
    conn
    |> put_resp_header("content-security-policy", @policy)
    |> put_resp_header("referrer-policy", "no-referrer")
    |> put_resp_header("x-content-type-options", "nosniff")
    |> html(@page)
  end
end
