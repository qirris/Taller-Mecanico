package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Vehiculo;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IVehiculos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Vehiculos implements IVehiculos {

    private static Vehiculos instancia;
    private Connection conexion;

    private Vehiculos() {
    }

    static Vehiculos getInstancia() {
        if (instancia == null) {
            instancia = new Vehiculos();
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

    @Override
    public List<Vehiculo> get() {
        List<Vehiculo> vehiculos = new ArrayList<>();
        String sql = "SELECT marca, modelo, matricula FROM vehiculos";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            ResultSet resultado = sentencia.executeQuery();

            while (resultado.next()) {
                Vehiculo vehiculo = new Vehiculo(
                        resultado.getString("marca"),
                        resultado.getString("modelo"),
                        resultado.getString("matricula"));
                vehiculos.add(vehiculo);
            }

            resultado.close();
            sentencia.close();
        } catch (SQLException e) {
            System.out.println(
                    "Error al consultar los vehículos: " + e.getMessage());
        }

        return vehiculos;
    }

    @Override
    public void insertar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                vehiculo, "No se puede insertar un vehículo nulo.");

        String sql = "INSERT INTO vehiculos (marca, modelo, matricula) "
                + "VALUES (?, ?, ?)";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            sentencia.setString(1, vehiculo.marca());
            sentencia.setString(2, vehiculo.modelo());
            sentencia.setString(3, vehiculo.matricula());

            sentencia.executeUpdate();
            sentencia.close();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "No se ha podido insertar el vehículo: "
                            + e.getMessage());
        }
    }

    @Override
    public Vehiculo buscar(Vehiculo vehiculo) {
        Objects.requireNonNull(
                vehiculo, "No se puede buscar un vehículo nulo.");

        Vehiculo vehiculoEncontrado = null;
        String sql = "SELECT marca, modelo, matricula FROM vehiculos "
                + "WHERE matricula = ?";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            sentencia.setString(1, vehiculo.matricula());
            ResultSet resultado = sentencia.executeQuery();

            if (resultado.next()) {
                vehiculoEncontrado = new Vehiculo(
                        resultado.getString("marca"),
                        resultado.getString("modelo"),
                        resultado.getString("matricula"));
            }

            resultado.close();
            sentencia.close();
        } catch (SQLException e) {
            System.out.println(
                    "Error al buscar el vehículo: " + e.getMessage());
        }

        return vehiculoEncontrado;
    }

    @Override
    public void borrar(Vehiculo vehiculo) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                vehiculo, "No se puede borrar un vehículo nulo.");

        String sqlTrabajos = "SELECT COUNT(*) FROM trabajos "
                + "WHERE vehiculo = ?";
        String sqlBorrar = "DELETE FROM vehiculos WHERE matricula = ?";

        try {
            PreparedStatement sentenciaTrabajos =
                    conexion.prepareStatement(sqlTrabajos);
            sentenciaTrabajos.setString(1, vehiculo.matricula());
            ResultSet resultado = sentenciaTrabajos.executeQuery();

            resultado.next();
            int numeroTrabajos = resultado.getInt(1);

            resultado.close();
            sentenciaTrabajos.close();

            if (numeroTrabajos > 0) {
                throw new TallerMecanicoExcepcion(
                        "No se puede borrar el vehículo porque tiene trabajos.");
            }

            PreparedStatement sentencia =
                    conexion.prepareStatement(sqlBorrar);
            sentencia.setString(1, vehiculo.matricula());

            int filas = sentencia.executeUpdate();
            sentencia.close();

            if (filas == 0) {
                throw new TallerMecanicoExcepcion(
                        "No existe ningún vehículo con esa matrícula.");
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "No se ha podido borrar el vehículo: "
                            + e.getMessage());
        }
    }
}