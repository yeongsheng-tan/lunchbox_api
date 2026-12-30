defmodule LunchboxApi.Accounts.User do
  use Ecto.Schema
  import Ecto.Changeset

  # Created when the owner of the address first signs in with an emailed code.
  schema "users" do
    field :email, :string

    timestamps()
  end

  def validate_email(changeset) do
    changeset
    |> validate_required([:email])
    |> update_change(:email, &(&1 |> String.trim() |> String.downcase() |> ascii_domain()))
    |> validate_format(:email, ~r/\A[^\s@[:cntrl:]]+@[!-?A-~]+\z/,
      message: "must be an email address"
    )
    # Would need SMTPUTF8, which Brevo doesn't offer.
    |> validate_format(:email, ~r/\A[\x00-\x7F]*(@|\z)/,
      message: "can't have special characters before the @: our mail service can't send there"
    )
    |> validate_length(:email, max: 160, count: :bytes)
  end

  # "例子.公司" becomes "xn--fsqu00a.xn--55qx5d": mail can only be sent to that spelling.
  # What can't be encoded stays as it is, and is refused.
  defp ascii_domain(email) do
    with [name, domain] <- String.split(email, "@"),
         false <- domain =~ ~r/\A[\x00-\x7F]*\z/ do
      "#{name}@#{:idna.encode(String.to_charlist(domain), uts46: true)}"
    else
      _ -> email
    end
  catch
    :exit, _ -> email
  end
end
