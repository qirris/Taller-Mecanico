package org.iesalandalus.programacion.tallermecanico.modelo.negocio.mysql;

import org.iesalandalus.programacion.tallermecanico.modelo.TallerMecanicoExcepcion;
import org.iesalandalus.programacion.tallermecanico.modelo.dominio.Cliente;
import org.iesalandalus.programacion.tallermecanico.modelo.negocio.IClientes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Clientes implements IClientes {

    private static Clientes instancia;
    private Connection conexion;

    private Clientes() {
    }

    static Clientes getInstancia() {
        if (instancia == null) {
            instancia = new Clientes();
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
    public List<Cliente> get() {
        List<Cliente> clientes = new ArrayList<>();
        String sql = "SELECT nombre, dni, telefono FROM clientes";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            ResultSet resultado = sentencia.executeQuery();

            while (resultado.next()) {
                Cliente cliente = new Cliente(
                        resultado.getString("nombre"),
                        resultado.getString("dni"),
                        resultado.getString("telefono"));
                clientes.add(cliente);
            }

            resultado.close();
            sentencia.close();
        } catch (SQLException e) {
            System.out.println(
                    "Error al consultar los clientes: " + e.getMessage());
        }

        return clientes;
    }

    @Override
    public void insertar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                cliente, "No se puede insertar un cliente nulo.");

        String sql = "INSERT INTO clientes (nombre, dni, telefono) "
                + "VALUES (?, ?, ?)";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            sentencia.setString(1, cliente.getNombre());
            sentencia.setString(2, cliente.getDni());
            sentencia.setString(3, cliente.getTelefono());

            sentencia.executeUpdate();
            sentencia.close();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "No se ha podido insertar el cliente: "
                            + e.getMessage());
        }
    }

    @Override
    public Cliente modificar(Cliente cliente, String nombre, String telefono)
            throws TallerMecanicoExcepcion {

        Objects.requireNonNull(
                cliente, "No se puede modificar un cliente nulo.");

        Cliente clienteEncontrado = buscar(cliente);
        if (clienteEncontrado == null) {
            throw new TallerMecanicoExcepcion(
                    "No existe ningún cliente con ese DNI.");
        }

        if (nombre != null && !nombre.isBlank()) {
            clienteEncontrado.setNombre(nombre);
        }
        if (telefono != null && !telefono.isBlank()) {
            clienteEncontrado.setTelefono(telefono);
        }

        String sql = "UPDATE clientes SET nombre = ?, telefono = ? "
                + "WHERE dni = ?";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            sentencia.setString(1, clienteEncontrado.getNombre());
            sentencia.setString(2, clienteEncontrado.getTelefono());
            sentencia.setString(3, clienteEncontrado.getDni());

            sentencia.executeUpdate();
            sentencia.close();
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "No se ha podido modificar el cliente: "
                            + e.getMessage());
        }

        return clienteEncontrado;
    }

    @Override
    public Cliente buscar(Cliente cliente) {
        Objects.requireNonNull(
                cliente, "No se puede buscar un cliente nulo.");

        Cliente clienteEncontrado = null;
        String sql = "SELECT nombre, dni, telefono FROM clientes "
                + "WHERE dni = ?";

        try {
            PreparedStatement sentencia = conexion.prepareStatement(sql);
            sentencia.setString(1, cliente.getDni());
            ResultSet resultado = sentencia.executeQuery();

            if (resultado.next()) {
                clienteEncontrado = new Cliente(
                        resultado.getString("nombre"),
                        resultado.getString("dni"),
                        resultado.getString("telefono"));
            }

            resultado.close();
            sentencia.close();
        } catch (SQLException e) {
            System.out.println(
                    "Error al buscar el cliente: " + e.getMessage());
        }

        return clienteEncontrado;
    }

    @Override
    public void borrar(Cliente cliente) throws TallerMecanicoExcepcion {
        Objects.requireNonNull(
                cliente, "No se puede borrar un cliente nulo.");

        String sqlTrabajos = "SELECT COUNT(*) FROM trabajos "
                + "WHERE cliente = ?";
        String sqlBorrar = "DELETE FROM clientes WHERE dni = ?";

        try {
            PreparedStatement sentenciaTrabajos =
                    conexion.prepareStatement(sqlTrabajos);
            sentenciaTrabajos.setString(1, cliente.getDni());
            ResultSet resultado = sentenciaTrabajos.executeQuery();

            resultado.next();
            int numeroTrabajos = resultado.getInt(1);

            resultado.close();
            sentenciaTrabajos.close();

            if (numeroTrabajos > 0) {
                throw new TallerMecanicoExcepcion(
                        "No se puede borrar el cliente porque tiene trabajos.");
            }

            PreparedStatement sentencia =
                    conexion.prepareStatement(sqlBorrar);
            sentencia.setString(1, cliente.getDni());

            int filas = sentencia.executeUpdate();
            sentencia.close();

            if (filas == 0) {
                throw new TallerMecanicoExcepcion(
                        "No existe ningún cliente con ese DNI.");
            }
        } catch (SQLException e) {
            throw new TallerMecanicoExcepcion(
                    "No se ha podido borrar el cliente: "
                            + e.getMessage());
        }
    }
}