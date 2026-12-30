defmodule Lunchquest.FakeNative do
  @moduledoc """
  Stands in for the phone's native code, which can't load on a computer. Every call reaches
  the test as `{:native, function, args}`.
  """

  def install(platform) do
    test = self()
    stub(:mob_nif, test, platform: platform, request_permission: 1)
    stub(:mob_notify_nif, test, notify_schedule: 1, notify_cancel: 1)

    ExUnit.Callbacks.on_exit(fn ->
      for module <- [:mob_nif, :mob_notify_nif], do: unload(module)
    end)
  end

  defp stub(module, test, functions) do
    unload(module)
    test = test |> :erlang.pid_to_list() |> to_string()

    body =
      for {name, spec} <- functions do
        if is_integer(spec) do
          args = Macro.generate_arguments(spec, __MODULE__)

          quote do
            def unquote(name)(unquote_splicing(args)) do
              send(
                :erlang.list_to_pid(~c"#{unquote(test)}"),
                {:native, unquote(name), unquote(args)}
              )

              :ok
            end
          end
        else
          quote do: def(unquote(name)(), do: unquote(spec))
        end
      end

    Code.put_compiler_option(:ignore_module_conflict, true)
    Module.create(module, body, Macro.Env.location(__ENV__))
    Code.put_compiler_option(:ignore_module_conflict, false)
  end

  defp unload(module) do
    :code.purge(module)
    :code.delete(module)
  end
end
