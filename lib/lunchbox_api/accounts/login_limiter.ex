defmodule LunchboxApi.Accounts.LoginLimiter do
  @moduledoc """
  Counts events per key, such as mails to one address, in 5-minute windows or per day.

  Keyed on email, not IP: clients can forge the X-Forwarded-For header our IP comes from.
  """
  # shortcut: counts live on one node; move them to the database when running several replicas
  use GenServer

  @window :timer.minutes(5)

  def start_link(_opts), do: GenServer.start_link(__MODULE__, nil, name: __MODULE__)

  @doc "Counts an event. Returns false once `key` had more than `max` in this window."
  def allow?(key, max),
    do: :ets.update_counter(__MODULE__, key, 1, {key, 0}) <= max

  @doc "Like `allow?/2`, but counts for the whole day (UTC)."
  def allow_daily?(key, max), do: allow?({:daily, Date.utc_today(), key}, max)

  @doc "Whether `allow_daily?/2` would return true, without counting."
  def daily_left?(key, max) do
    case :ets.lookup(__MODULE__, {:daily, Date.utc_today(), key}) do
      [{_key, count}] -> count < max
      [] -> true
    end
  end

  @impl true
  def init(_) do
    :ets.new(__MODULE__, [:named_table, :public, write_concurrency: true])
    :timer.send_interval(@window, :new_window)
    {:ok, nil}
  end

  @impl true
  def handle_info(:new_window, state) do
    today = Date.utc_today()

    :ets.select_delete(__MODULE__, [
      {{{:daily, :"$1", :_}, :_}, [{:"=:=", :"$1", {:const, today}}], [false]},
      {:_, [], [true]}
    ])

    {:noreply, state}
  end
end
