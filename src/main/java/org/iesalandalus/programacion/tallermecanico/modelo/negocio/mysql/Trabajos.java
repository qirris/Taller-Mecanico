package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.*;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.ITrabajos;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class Trabajos implements ITrabajos {

    private static Trabajos instancia;
    private Connection conexion;

    private Trabajos() {
    }

    static Trabajos getInstancia() {
        if (instancia == null) {
            instancia = new Trabajos();
        }
        return instancia;
    }

    @Override
    public void comenzar() {
        conexion = MySQL.getConexion();
    }

    @Override
    public void terminar() {
        MySQL.cerrarConexion();
        conexion = null;
    }

    // Leo los trabajos de la base de datos.
    private List<Trabajo> leer()
            throws SQLException, TallerMecanicoExcepcion {

        List<Trabajo> trabajos = new ArrayList<>();
        String sql = "SELECT * FROM trabajos";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {

            while (resultado.next()) {
                trabajos.add(crearTrabajo(resultado));
            }
        }

        return trabajos;
    }

    // Creo un trabajo con los datos de una fila.
    private Trabajo crearTrabajo(ResultSet resultado)
            throws SQLException, TallerMecanicoExcepcion {

        Cliente cliente = Clientes.getInstancia().buscar(
                Cliente.get(resultado.getString("cliente")));
        Vehiculo vehiculo = Vehiculos.getInstancia().buscar(
                Vehiculo.get(resultado.getString("vehiculo")));

        if (cliente == null || vehiculo == null) {
            throw new TallerMecanicoExcepcion(
                    "No se encuentra el cliente o el vehículo del trabajo.");
        }

        LocalDate fechaInicio =
                resultado.getDate("fechaInicio").toLocalDate();

        Trabajo trabajo;
        String tipo = resultado.getString("tipo");

        if ("Revisión".equals(tipo)) {
            trabajo = new Revision(cliente, vehiculo, fechaInicio);
        } else if ("Mecánico".equals(tipo)) {
            trabajo = new Mecanico(cliente, vehiculo, fechaInicio);
        } else {
            throw new TallerMecanicoExcepcion(
                    "El tipo de trabajo no es válido.");
        }

        int horas = resultado.getInt("horas");
        if (horas > 0) {
            trabajo.anadirHoras(horas);
        }

        if (trabajo instanceof Mecanico mecanico) {
            float precioMaterial = resultado.getFloat("precioMaterial");
            if (precioMaterial > 0) {
                mecanico.anadirPrecioMaterial(precioMaterial);
            }
        }

        Date fechaFin = resultado.getDate("fechaFin");
        if (fechaFin != null) {
            trabajo.cerrar(fechaFin.toLocalDate());
        }

        return trabajo;
    }

    @Override
    public List<Trabajo> get() {
        List<Trabajo> trabajos = new ArrayList<>();

        try {
            trabajos = leer();
        } catch (SQLException e) {
            System.out.println(
                    "Error al leer los trabajos: " + e.getMessage());
        } catch (TallerMecanicoExcepcion e) {
            System.out.println(
                    "Error al recuperar un trabajo: " + e.getMessage());
        }

        return trabajos;
    }

    @Override
    public List<Trabajo> get(Cliente cliente) {
        Objects.requireNonNull(cliente, "El cliente no puede ser nulo.");

        List<Trabajo> trabajosCliente = new ArrayList<>();
        for (Trabajo trabajo : get()) {
            if (trabajo.getCliente().equals(cliente)) {
                trabajosCliente.add(trabajo);
            }
        }

        return trabajosCliente;
    }

    @Override
    public List<Trabajo> get(Vehiculo vehiculo) {
        Objects.requireNonNull(vehiculo, "El vehículo no puede ser nulo.");

        List<Trabajo> trabajosVehiculo = new ArrayList<>();
        for (Trabajo trabajo : get()) {
            if (trabajo.getVehiculo().equals(vehiculo)) {
                trabajosVehiculo.add(trabajo);
            }
        }

        return trabajosVehiculo;
    }

    private Map<TipoTrabajo, Integer> inicializarEstadisticas() {
        Map<TipoTrabajo, Integer> estadisticas =
                new EnumMap<>(TipoTrabajo.class);

        for (TipoTrabajo tipo : TipoTrabajo.values()) {
            estadisticas.put(tipo, 0);
        }

        return estadisticas;
    }

    @Override
    public Map<TipoTrabajo, Integer> getEstadisticasMensuales(LocalDate mes) {
        Objects.requireNonNull(mes, "El mes no puede ser nulo.");

        Map<TipoTrabajo, Integer> estadisticas = inicializarEstadisticas();

        for (Trabajo trabajo : get()) {
            LocalDate fecha = trabajo.getFechaInicio();

            if (fecha.getMonthValue() == mes.getMonthValue()
                    && fecha.getYear() == mes.getYear()) {
                TipoTrabajo tipo = TipoTrabajo.get(trabajo);
                estadisticas.put(tipo, estadisticas.get(tipo) + 1);
            }
        }

        return estadisticas;
    }

    @Override
    public void insertar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                trabajo, "No se puede insertar un trabajo nulo.");

        String sql = "INSERT INTO trabajos "
                + "(cliente, vehiculo, fechaInicio, fechaFin, tipo, "
                + "horas, precioMaterial) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try {
            comprobarTrabajo(
                    trabajo.getCliente(),
                    trabajo.getVehiculo(),
                    trabajo.getFechaInicio());

            try (PreparedStatement sentencia =
                         conexion.prepareStatement(sql)) {
                sentencia.setString(1, trabajo.getCliente().getDni());
                sentencia.setString(2, trabajo.getVehiculo().matricula());
                sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));
                sentencia.setDate(4, trabajo.getFechaFin() == null
                        ? null : Date.valueOf(trabajo.getFechaFin()));
                sentencia.setString(5, TipoTrabajo.get(trabajo).toString());
                sentencia.setInt(6, trabajo.getHoras());
                sentencia.setFloat(7, trabajo instanceof Mecanico mecanico
                        ? mecanico.getPrecioMaterial() : 0);

                sentencia.executeUpdate();
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "Error al insertar el trabajo: " + e.getMessage());
        }
    }

    // Compruebo que el cliente y el vehículo puedan tener este trabajo.
    private void comprobarTrabajo(
            Cliente cliente, Vehiculo vehiculo, LocalDate fechaInicio)
            throws SQLException, TallerMecanicoExcepcion {

        for (Trabajo trabajo : leer()) {
            if (!trabajo.estaCerrado()) {
                if (trabajo.getCliente().equals(cliente)) {
                    throw new TallerMecanicoExcepcion(
                            "El cliente tiene otro trabajo en curso.");
                }
                if (trabajo.getVehiculo().equals(vehiculo)) {
                    throw new TallerMecanicoExcepcion(
                            "El vehículo está actualmente en el taller.");
                }
            } else {
                if (trabajo.getCliente().equals(cliente)
                        && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion(
                            "El cliente tiene otro trabajo posterior.");
                }
                if (trabajo.getVehiculo().equals(vehiculo)
                        && !fechaInicio.isAfter(trabajo.getFechaFin())) {
                    throw new TallerMecanicoExcepcion(
                            "El vehículo tiene otro trabajo posterior.");
                }
            }
        }
    }

    @Override
    public Trabajo buscar(Trabajo trabajo) {
        Objects.requireNonNull(
                trabajo, "No se puede buscar un trabajo nulo.");

        for (Trabajo encontrado : get()) {
            if (encontrado.equals(trabajo)) {
                return encontrado;
            }
        }

        return null;
    }

    private Trabajo getTrabajoAbierto(Vehiculo vehiculo)
            throws SQLException, TallerMecanicoExcepcion {

        Objects.requireNonNull(vehiculo, "El vehículo no puede ser nulo.");

        for (Trabajo trabajo : leer()) {
            if (trabajo.getVehiculo().equals(vehiculo)
                    && !trabajo.estaCerrado()) {
                return trabajo;
            }
        }

        throw new TallerMecanicoExcepcion(
                "No existe ningún trabajo abierto para ese vehículo.");
    }

    // Guardo los cambios de horas, material y fecha de fin.
    private void actualizar(Trabajo trabajo)
            throws SQLException, TallerMecanicoExcepcion {

        String sql = "UPDATE trabajos "
                + "SET horas = ?, precioMaterial = ?, fechaFin = ? "
                + "WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, trabajo.getHoras());
            sentencia.setFloat(2, trabajo instanceof Mecanico mecanico
                    ? mecanico.getPrecioMaterial() : 0);
            sentencia.setDate(3, trabajo.getFechaFin() == null
                    ? null : Date.valueOf(trabajo.getFechaFin()));
            sentencia.setString(4, trabajo.getCliente().getDni());
            sentencia.setString(5, trabajo.getVehiculo().matricula());
            sentencia.setDate(6, Date.valueOf(trabajo.getFechaInicio()));

            if (sentencia.executeUpdate() == 0) {
                throw new TallerMecanicoExcepcion(
                        "No se ha podido actualizar el trabajo.");
            }
        }
    }

    @Override
    public Trabajo anadirHoras(Trabajo trabajo, int horas)
            throws TallerMecanicoExcepcion {

        Objects.requireNonNull(
                trabajo, "No se puede añadir horas a un trabajo nulo.");

        try {
            Trabajo encontrado = getTrabajoAbierto(trabajo.getVehiculo());
            encontrado.anadirHoras(horas);
            actualizar(encontrado);
            return encontrado;
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "Error al añadir las horas: " + e.getMessage());
        }
    }

    @Override
    public Trabajo anadirPrecioMaterial(Trabajo trabajo, float precioMaterial)
            throws TallerMecanicoExcepcion {

        Objects.requireNonNull(
                trabajo, "No se puede añadir material a un trabajo nulo.");

        try {
            Trabajo encontrado = getTrabajoAbierto(trabajo.getVehiculo());

            if (encontrado instanceof Mecanico mecanico) {
                mecanico.anadirPrecioMaterial(precioMaterial);
            } else {
                throw new TallerMecanicoExcepcion(
                        "No se puede añadir material a una revisión.");
            }

            actualizar(encontrado);
            return encontrado;
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "Error al añadir el material: " + e.getMessage());
        }
    }

    @Override
    public Trabajo cerrar(Trabajo trabajo, LocalDate fechaFin)
            throws TallerMecanicoExcepcion {

        Objects.requireNonNull(
                trabajo, "No se puede cerrar un trabajo nulo.");

        try {
            Trabajo encontrado = getTrabajoAbierto(trabajo.getVehiculo());
            encontrado.cerrar(fechaFin);
            actualizar(encontrado);
            return encontrado;
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "Error al cerrar el trabajo: " + e.getMessage());
        }
    }

    @Override
    public void borrar(Trabajo trabajo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                trabajo, "No se puede borrar un trabajo nulo.");

        String sql = "DELETE FROM trabajos "
                + "WHERE cliente = ? AND vehiculo = ? AND fechaInicio = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, trabajo.getCliente().getDni());
            sentencia.setString(2, trabajo.getVehiculo().matricula());
            sentencia.setDate(3, Date.valueOf(trabajo.getFechaInicio()));

            if (sentencia.executeUpdate() == 0) {
                throw new TallerMecanicoExcepcion(
                        "No existe ningún trabajo igual.");
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "Error al borrar el trabajo: " + e.getMessage());
        }
    }
}