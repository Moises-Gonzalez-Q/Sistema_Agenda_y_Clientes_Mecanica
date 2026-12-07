package model.signup;

public class EmpresaSignUp {
    private String nombreEmpresa;
    private String razonSocial;
    private String correo;

    public EmpresaSignUp() {
    }

    public EmpresaSignUp(String nombreEmpresa, String razonSocial, String correo) {
        this.nombreEmpresa = nombreEmpresa;
        this.razonSocial = razonSocial;
        this.correo = correo;
    }


    //>>>>> GET <<<<<

    public String getNombreEmpresa() {
        return nombreEmpresa;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getCorreo() {
        return correo;
    }


    //>>>>> SET <<<<<


    public void setNombreEmpresa(String nombreEmpresa) {
        this.nombreEmpresa = nombreEmpresa;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }
}
