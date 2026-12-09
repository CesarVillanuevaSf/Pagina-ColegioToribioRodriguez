package com.utp.Proyecto_ColegioToribio.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "Roles")
public class Rol {

    @Id
    private Integer id;
    private String nombre;

    protected Rol() {
    }

    public String getNombre() {
        return nombre;
    }
}
