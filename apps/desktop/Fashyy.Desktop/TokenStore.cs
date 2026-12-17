using Windows.Security.Credentials;

namespace Fashyy.Desktop;

public static class TokenStore
{
    private const string Resource = "Fashyy.Api";

    public static string? Load()
    {
        try
        {
            var vault = new PasswordVault();
            var credential = vault.FindAllByResource(Resource).FirstOrDefault();
            if (credential is null)
            {
                return null;
            }
            credential.RetrievePassword();
            return credential.Password;
        }
        catch
        {
            return null;
        }
    }

    public static void Save(string? token)
    {
        try
        {
            var vault = new PasswordVault();
            foreach (var credential in vault.FindAllByResource(Resource))
            {
                vault.Remove(credential);
            }
            if (!string.IsNullOrWhiteSpace(token))
            {
                vault.Add(new PasswordCredential(Resource, Environment.UserName, token.Trim()));
            }
        }
        catch
        {
        }
    }
}
