defmodule Lunchquest.SignInScreen do
  @moduledoc """
  Signs in without a password, creating an account for a new email. Leads to the home screen.

  Asks for an email address first. Then `:pending` holds the sign-in that waits for the
  emailed link to be opened, or its code to be typed.
  """
  use Mob.Screen

  import Mob.Socket, only: [assign: 2, start_async: 3, reset_to: 4]

  alias Lunchquest.Session

  @impl true
  def mount(params, _session, socket) do
    {:ok,
     assign(socket,
       pending: sent(Session.pending()),
       email: "",
       code: "",
       busy: false,
       error: nil,
       notice: params[:notice]
     )}
  end

  # Only claim "We emailed you" once the server accepted the request. It never tells whether
  # the mail went out: that would show who has an account.
  defp sent(%{"sent" => true} = pending), do: pending
  defp sent(_), do: nil

  @impl true
  def handle_info({:change, field, text}, socket) when field in [:email, :code],
    do: {:noreply, assign(socket, %{field => text})}

  # An answer still on its way belongs to the step that asked for it.
  def handle_info({event, _}, %{assigns: %{busy: true}} = socket)
      when event in [:tap, :submit, :link],
      do: {:noreply, socket}

  def handle_info({event, :go}, %{assigns: %{pending: nil, email: email}} = socket)
      when event in [:tap, :submit],
      do: {:noreply, request_code(socket, String.trim(email))}

  def handle_info({event, :go}, %{assigns: %{code: code}} = socket)
      when event in [:tap, :submit],
      do: {:noreply, sign_in(socket, socket.assigns.pending, String.trim(code))}

  def handle_info({:tap, :resend}, %{assigns: %{pending: %{"email" => email}}} = socket),
    do: {:noreply, request_code(socket, email)}

  def handle_info({:tap, :start_over}, socket),
    do: {:noreply, assign(socket, pending: nil, code: "", error: nil, notice: nil)}

  # Any app can open such a link, but a code only works with this phone's verifier.
  def handle_info({:link, %{url: url}}, socket) do
    case URI.new(url) do
      {:ok, %URI{scheme: "lunchquest", host: "sign-in", fragment: code}} when is_binary(code) ->
        {:noreply, open_link(socket, code)}

      _ ->
        {:noreply, socket}
    end
  end

  def handle_info(_message, socket), do: {:noreply, socket}

  # The stored one also counts: the email may arrive although the answer to our request didn't.
  defp open_link(socket, code) do
    case socket.assigns.pending || Session.pending() do
      nil ->
        assign(socket,
          error:
            "That link only works on the phone that asked for it. Enter your email to get one here."
        )

      pending ->
        sign_in(socket, pending, code)
    end
  end

  defp request_code(socket, ""), do: assign(socket, error: "Enter your email.", notice: nil)

  # Stored before it is used, so a code that gets emailed always has its verifier here.
  defp request_code(socket, email) do
    %{"verifier" => verifier} = pending = pending_for(email)

    case Session.put_pending(pending) do
      :ok ->
        run(socket, {:request_code, pending}, fn -> api().request_code(email, verifier) end)

      {:error, _} ->
        cannot_store(socket)
    end
  end

  # Asking again for the same email keeps the verifier, so an earlier email still works.
  defp pending_for(email) do
    case Session.pending() do
      %{"email" => ^email} = pending ->
        pending

      _ ->
        verifier = Base.url_encode64(:crypto.strong_rand_bytes(32), padding: false)
        %{"email" => email, "verifier" => verifier}
    end
  end

  defp sign_in(socket, _pending, ""), do: assign(socket, error: "Enter the code from the email.")

  defp sign_in(socket, %{"verifier" => verifier}, code),
    do: run(socket, :sign_in, fn -> api().sign_in(code, verifier) end)

  defp run(socket, name, fun),
    do: socket |> assign(busy: true, error: nil, notice: nil) |> start_async(name, fun)

  @impl true
  def handle_async(name, result, socket),
    do: {:noreply, socket |> assign(busy: false) |> finish(name, result)}

  defp finish(socket, {:request_code, pending}, {:ok, :ok}) do
    pending = Map.put(pending, "sent", true)
    # If this fails, only a reopened app is affected: it asks for the email again.
    Session.put_pending(pending)
    assign(socket, pending: pending, code: "")
  end

  defp finish(socket, :sign_in, {:ok, {:ok, session}}) do
    case Session.put(session) do
      :ok -> reset_to(socket, Lunchquest.HomeScreen, %{}, scope: :all)
      {:error, _} -> cannot_store(socket)
    end
  end

  defp finish(socket, _name, {:ok, {:error, message}}) when is_binary(message),
    do: assign(socket, error: message)

  defp finish(socket, _name, _), do: assign(socket, error: "Something went wrong. Try again.")

  defp cannot_store(socket), do: assign(socket, error: "This phone couldn't store your sign-in.")

  defp api, do: Application.get_env(:lunchquest, :api, Lunchquest.Api)

  @impl true
  def render(assigns) do
    ~MOB"""
    <Scroll background={:background}>
      <Column fill_width={true} padding={:space_lg} gap={16}>
        <Text text="🍱 Lunchquest" text_size={:"3xl"} font_weight="bold" />
        <Text :if={@notice != nil} text={@notice} />
        {form(assigns)}
      </Column>
    </Scroll>
    """
  end

  defp form(%{pending: nil} = assigns) do
    ~MOB"""
    <Column fill_width={true} gap={16}>
      <Text
        text="Your lunchbox is private to you. Enter your email and we'll send you a link: no password needed, also if you're new."
        text_color={:muted}
      />
      <TextField
        fill_width={true}
        id="email"
        value={@email}
        placeholder="Email"
        keyboard={:email}
        max_length={160}
        on_change={{self(), :email}}
        on_submit={{self(), :go}}
      />
      <Text :if={@error != nil} text={@error} text_color={:error} />
      <Button text={if @busy, do: "…", else: "Email me a link"} on_tap={{self(), :go}} />
    </Column>
    """
  end

  defp form(assigns) do
    ~MOB"""
    <Column fill_width={true} gap={16}>
      <Text text={"We emailed #{@pending["email"]}. Open the link in it on this phone."} />
      <Text
        text="Reading your email elsewhere? Type the code from it. Nothing there? Check spam."
        text_color={:muted}
      />
      <TextField
        fill_width={true}
        id="code"
        value={@code}
        placeholder="Code, like ABCD-2345"
        autocapitalize={:none}
        max_length={20}
        on_change={{self(), :code}}
        on_submit={{self(), :go}}
      />
      <Text :if={@error != nil} text={@error} text_color={:error} />
      <Button text={if @busy, do: "…", else: "Sign in"} on_tap={{self(), :go}} />
      {link("Send another email", :resend)}
      {link("Use a different email", :start_over)}
    </Column>
    """
  end

  defp link(text, tag) do
    ~MOB"""
    <Button text={text} background={:background} text_color={:primary} on_tap={{self(), tag}} />
    """
  end
end
