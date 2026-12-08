package security;

import at.favre.lib.crypto.bcrypt.BCrypt;

import java.util.Arrays;


public class PasswordHasher {

    private static final int COST = 12;
    private static final String BCRYPT_PREFIX = "$2";

    private PasswordHasher(){
    }

    public static String hash(String passwordPlano)
    {

        if (passwordPlano == null || passwordPlano.isBlank())
        {
            throw new IllegalArgumentException("La contraseña no puede estar vacía");
        }

        char[] passwordChars = passwordPlano.toCharArray();

        try {
            return BCrypt.withDefaults().hashToString(COST, passwordChars);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "No se pudo generar el hash. Verifica que la contraseña no supere el máximo de BCrypt.",e);
        } finally{
        Arrays.fill(passwordChars, '\0');
        }
    }

    public static boolean verify(String passwordPlano, String hashGuardado)
    {

        if (passwordPlano == null || passwordPlano.isEmpty()
                || hashGuardado == null || hashGuardado.isBlank()
                || !hashGuardado.startsWith(BCRYPT_PREFIX))
        {
            return false;
        }

        char[] passwordChars = passwordPlano.toCharArray();

        try {
            BCrypt.Result resultado = BCrypt.verifyer().verify(passwordChars,hashGuardado);
            return resultado.validFormat && resultado.verified;
        } catch (IllegalArgumentException e)
        {
            return false;
        } finally {
            Arrays.fill(passwordChars,'\0');
        }
    }
}
