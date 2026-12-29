defmodule LunchboxApiWeb.TelemetryTest do
  use LunchboxApi.DataCase

  test "every database metric is one the repo really sends" do
    metrics = for m <- LunchboxApiWeb.Telemetry.metrics(), :query in m.event_name, do: m
    assert length(metrics) == 5

    ref = :telemetry_test.attach_event_handlers(self(), Enum.map(metrics, & &1.event_name))
    on_exit(fn -> :telemetry.detach(ref) end)
    LunchboxApi.Repo.query!("SELECT 1")

    for metric <- metrics do
      event = metric.event_name
      assert_received {^event, ^ref, measurements, _}
      # The sandbox pool the tests use doesn't report idle_time, the real one does.
      assert List.last(metric.name) in [:idle_time | Map.keys(measurements)]
    end
  end
end
