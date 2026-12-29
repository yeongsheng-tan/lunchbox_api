defmodule LunchboxApi.Accounts.LoginLimiter do
  @moduledoc """
  Allows 10 attempts per key (such as an email logging in) in each 5-minute window, unless
  the caller sets another limit, and 2 password hashes at a time, since each one takes 32 MiB
  of memory.

  Keyed on email, not IP: clients can forge the X-Forwarded-For header our IP comes from.
  """
  # shortcut: counts live on one node; move them to the database when running several replicas
  use GenServer

  @max_attempts 10
  @max_hashes 2
  @window :timer.minutes(5)

  def start_link(_opts), do: GenServer.start_link(__MODULE__, nil, name: __MODULE__)

  @doc "Counts an attempt. Returns false once `key` is over its limit."
  def allow?(key, max \\ @max_attempts),
    do: :ets.update_counter(__MODULE__, key, 1, {key, 0}) <= max

  @doc "Runs `fun`, which hashes a password, or returns `{:error, :busy}` when too many are running."
  def hashing(fun) do
    if allow?(:hashes, @max_hashes), do: fun.(), else: {:error, :busy}
  after
    :ets.update_counter(__MODULE__, :hashes, {2, -1, 0, 0}, {:hashes, 0})
  end

  @doc "Forgets the attempts after a successful login."
  def reset(email), do: :ets.delete(__MODULE__, email)

  @impl true
  def init(_) do
    :ets.new(__MODULE__, [:named_table, :public, write_concurrency: true])
    :timer.send_interval(@window, :new_window)
    {:ok, nil}
  end

  @impl true
  def handle_info(:new_window, state) do
    :ets.delete_all_objects(__MODULE__)
    {:noreply, state}
  end
end
