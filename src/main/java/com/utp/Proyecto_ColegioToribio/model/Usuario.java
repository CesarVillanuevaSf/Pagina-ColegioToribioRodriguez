package com.utp.Proyecto_ColegioToribio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "usuario")
public class Usuario {
    
    @Id 
    private Integer id;

    @Column  (name = "correo_electronico")
    private String correoElectronico;

    @Column (name = "contraseña")
    private String hashContrasena;

    @Column (name = "estado")
    private Integer estado;


    protected Usuario(){    
    }

    public String getCorreoElectronico(){
        return correoElectronico;
    }
    public String getHashContrasena(){
        return hashContrasena;
    }
    public boolean isActivo(){
        return Integer.valueOf(1).equals(estado);
    }
}
