package model.signup;

public class UsuarioSignUp {
    private String nombreUsuario;
    private String passwd;
    private String correo;

    public UsuarioSignUp() {
    }

    public UsuarioSignUp(String nombreUsuario, String passwd, String correo) {
        this.nombreUsuario = nombreUsuario;
        this.passwd = passwd;
        this.correo = correo;
    }

    //>>>>> GET <<<<<

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getPasswd() {
        return passwd;
    }

    public String getCorreo() {
        return correo;
    }


    //>>>> SET <<<<<


    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public void setPasswd(String passwd) {
        this.passwd = passwd;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }
}
