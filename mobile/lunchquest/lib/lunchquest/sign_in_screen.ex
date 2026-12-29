defmodule Lunchquest.SignInScreen do
  @moduledoc """
  Sign in, create an account or replace a forgotten password. Leads to the home screen.

  `:step` is what the form asks for: `:sign_in`, `:sign_up`, or the emailed code to
  `:verify` the address or `:reset` the password.
  """
  use Mob.Screen

  import Mob.Socket, only: [assign: 2, start_async: 3, reset_to: 4]

  alias Lunchquest.Session

  @impl true
  def mount(params, _session, socket) do
    {:ok,
     assign(socket,
       step: :sign_in,
       email: "",
       password: "",
       code: "",
       busy: false,
       error: nil,
       notice: params[:notice]
     )}
  end

  @impl true
  def handle_info({:change, field, text}, socket) when field in [:email, :password, :code],
    do: {:noreply, assign(socket, %{field => text})}

  # An answer still on its way belongs to the step that asked for it.
  def handle_info({event, _}, %{assigns: %{busy: true}} = socket) when event in [:tap, :submit],
    do: {:noreply, socket}

  def handle_info({:tap, {:step, step}}, socket),
    do: {:noreply, assign(socket, step: step, code: "", error: nil, notice: nil)}

  def handle_info({event, :go}, socket) when event in [:tap, :submit],
    do: {:noreply, submit(socket, socket.assigns)}

  def handle_info({:tap, :forgot}, %{assigns: %{email: email}} = socket) do
    if String.trim(email) == "",
      do: {:noreply, assign(socket, error: "Enter your email first.", notice: nil)},
      else: {:noreply, run(socket, :forgot, fn -> api().forgot_password(email) end)}
  end

  # Signing in with an unverified address sends another code.
  def handle_info({:tap, :resend}, %{assigns: %{email: email, password: password}} = socket),
    do: {:noreply, run(socket, :go, fn -> api().sign_in(email, password) end)}

  def handle_info(_message, socket), do: {:noreply, socket}

  defp submit(socket, %{step: step, email: email, password: password, code: code}) do
    cond do
      String.trim(email) == "" or password == "" ->
        assign(socket, error: "Enter your email and password.", notice: nil)

      step in [:verify, :reset] and String.trim(code) == "" ->
        assign(socket, error: "Enter the code from the email.")

      true ->
        run(socket, :go, fn -> request(step, email, password, code) end)
    end
  end

  defp request(:sign_in, email, password, _code), do: api().sign_in(email, password)
  defp request(:verify, email, password, code), do: api().verify_email(email, code, password)
  defp request(:reset, email, password, code), do: api().reset_password(email, code, password)

  defp request(:sign_up, email, password, _code) do
    with {:ok, _user} <- api().register(email, password), do: {:error, :unverified}
  end

  defp run(socket, name, fun),
    do: socket |> assign(busy: true, error: nil, notice: nil) |> start_async(name, fun)

  @impl true
  def handle_async(name, result, socket),
    do: {:noreply, socket |> assign(busy: false) |> finish(name, result)}

  defp finish(socket, :forgot, {:ok, :ok}) do
    assign(socket,
      step: :reset,
      password: "",
      code: "",
      notice: "If #{socket.assigns.email} has an account, we emailed it a code."
    )
  end

  defp finish(socket, :go, {:ok, {:ok, session}}) do
    case Session.put(session) do
      :ok -> reset_to(socket, Lunchquest.HomeScreen, %{}, scope: :all)
      {:error, _} -> assign(socket, error: "This phone couldn't store your sign-in.")
    end
  end

  defp finish(socket, :go, {:ok, {:error, :unverified}}) do
    assign(socket,
      step: :verify,
      code: "",
      notice:
        "Enter the code we emailed to #{socket.assigns.email}. Nothing there? Check spam, or try again in 5 minutes."
    )
  end

  defp finish(socket, _name, {:ok, {:error, message}}) when is_binary(message),
    do: assign(socket, error: message)

  defp finish(socket, _name, _), do: assign(socket, error: "Something went wrong. Try again.")

  defp api, do: Application.get_env(:lunchquest, :api, Lunchquest.Api)

  @impl true
  def render(assigns) do
    ~MOB"""
    <Scroll background={:background}>
      <Column fill_width={true} padding={:space_lg} gap={16}>
        <Text text="🍱 Lunchquest" text_size={:"3xl"} font_weight="bold" />
        <Text text={intro(@step)} text_color={:muted} />
        <Text :if={@notice != nil} text={@notice} />
        <TextField
          :if={@step != :verify}
          fill_width={true}
          id="email"
          value={@email}
          placeholder="Email"
          keyboard={:email}
          max_length={160}
          on_change={{self(), :email}}
        />
        <TextField
          :if={@step in [:verify, :reset]}
          fill_width={true}
          id="code"
          value={@code}
          placeholder="Code, like ABCD-2345"
          max_length={20}
          on_change={{self(), :code}}
          on_submit={{self(), :go}}
        />
        <TextField
          :if={@step != :verify}
          fill_width={true}
          id="password"
          value={@password}
          placeholder={password_hint(@step)}
          secure={true}
          max_length={128}
          on_change={{self(), :password}}
          on_submit={{self(), :go}}
        />
        <Text :if={@error != nil} text={@error} text_color={:error} />
        <Button text={if @busy, do: "…", else: action(@step)} on_tap={{self(), :go}} />
        {links(@step)}
      </Column>
    </Scroll>
    """
  end

  defp intro(:verify), do: "One last step to finish creating your account."
  defp intro(:reset), do: "Enter the code and choose a new password."
  defp intro(_step), do: "Your lunchbox is private to your account."

  defp action(:sign_in), do: "Sign in"
  defp action(:sign_up), do: "Create account"
  defp action(:verify), do: "Verify email"
  defp action(:reset), do: "Save new password"

  defp password_hint(:sign_in), do: "Password"
  defp password_hint(:sign_up), do: "Password (12 characters or more)"
  defp password_hint(:reset), do: "New password (12 characters or more)"

  defp links(:sign_in),
    do: [
      link("I'm new here", {:step, :sign_up}),
      link("Forgot password?", :forgot),
      link("I have a reset code", {:step, :reset})
    ]

  defp links(:sign_up), do: [link("I already have an account", {:step, :sign_in})]
  defp links(:verify), do: [link("Send another code", :resend), back()]
  defp links(:reset), do: [link("Send another code", :forgot), back()]

  defp back, do: link("Back to sign in", {:step, :sign_in})

  defp link(text, tag) do
    ~MOB"""
    <Button text={text} background={:background} text_color={:primary} on_tap={{self(), tag}} />
    """
  end
end
