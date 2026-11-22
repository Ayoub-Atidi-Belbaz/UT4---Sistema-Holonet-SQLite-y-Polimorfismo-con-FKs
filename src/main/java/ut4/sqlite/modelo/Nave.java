package ut4.sqlite.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;

/**
 * Clase base abstracta de la jerarquía polimórfica de naves.
 * La defino abstracta para no instanciar naves genéricas, sino cazas o destructores.
 * Aplico la estrategia de herencia JOINED para normalizar las tablas en SQLite.
 *
 * @author Ayoub Atidi Belbaz
 */
@Entity
@Table(name = "naves")
// Elijo la estrategia JOINED para separar campos comunes de los específicos sin dejar nulos
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Nave implements Serializable {

    // Clave primaria autogenerada en SQLite
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "nave_id")
    private int id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "modelo", nullable = false, length = 50)
    private String modelo;

    @Column(name = "estado_sistema", nullable = false, length = 20)
    private String estadoSistema;

    // Relación ManyToOne con carga perezosa (LAZY) para optimizar memoria
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planeta_origen_id")
    private Planeta planetaOrigen;

    public Nave() {
    }

    public Nave(String nombre, String modelo, String estadoSistema) {
        this.nombre = nombre;
        this.modelo = modelo;
        this.estadoSistema = estadoSistema;
    }

    public Nave(String nombre, String modelo, String estadoSistema, Planeta planetaOrigen) {
        this.nombre = nombre;
        this.modelo = modelo;
        this.estadoSistema = estadoSistema;
        this.planetaOrigen = planetaOrigen;
    }

    public int getId() {
        int resultado = this.id;
        return resultado;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        String resultado = this.nombre;
        return resultado;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getModelo() {
        String resultado = this.modelo;
        return resultado;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getEstadoSistema() {
        String resultado = this.estadoSistema;
        return resultado;
    }

    public void setEstadoSistema(String estadoSistema) {
        this.estadoSistema = estadoSistema;
    }

    public Planeta getPlanetaOrigen() {
        Planeta resultado = this.planetaOrigen;
        return resultado;
    }

    public void setPlanetaOrigen(Planeta planetaOrigen) {
        this.planetaOrigen = planetaOrigen;
    }

    @Override
    public String toString() {
        String origen = "Sin asignar";
        if (planetaOrigen != null) {
            origen = planetaOrigen.getNombre();
        }
        String resultado = "Nave [ID=" + id + ", Nombre=" + nombre + ", Modelo=" + modelo 
                + ", Estado=" + estadoSistema + ", Planeta=" + origen + "]";
        return resultado;
    }
}
