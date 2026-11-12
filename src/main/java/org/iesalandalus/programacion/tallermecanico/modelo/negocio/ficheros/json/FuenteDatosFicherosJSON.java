package org.iesalandalus.programacion.tallermecanico.modelo.negocio.ficheros.json;

import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IFuenteDatos;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

public class FuenteDatosFicherosJSON implements IFuenteDatos {

    // Devuelve los clientes del fichero JSON
    @Override
    public IClientes crearClientes() {
        return Clientes.getInstancia();
    }

    // Devuelve los vehículos del fichero JSON
    @Override
    public IVehiculos crearVehiculos() {
        return Vehiculos.getInstancia();
    }

    // Devuelve los trabajos del fichero JSON
    @Override
    public ITrabajos crearTrabajos() {
        return Trabajos.getInstancia();
    }
}