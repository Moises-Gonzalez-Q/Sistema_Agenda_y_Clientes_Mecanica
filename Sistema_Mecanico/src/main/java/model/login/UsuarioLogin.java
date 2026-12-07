package model.login;

public class UsuarioLogin {
    private String nombreUsuario;
    private String password;
    private String nombreEmpresa;

    public UsuarioLogin() {
    }

    public UsuarioLogin(String nombreUsuario, String password, String nombreEmpresa) {
        this.nombreUsuario = nombreUsuario;
        this.password = password;
        this.nombreEmpresa = nombreEmpresa;
    }


    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getPassword() {
        return password;
    }
    public String getNombreEmpresa() {
        return nombreEmpresa;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setNombreEmpresa(String nombreEmpresa) {
        this.nombreEmpresa = nombreEmpresa;
    }
}
