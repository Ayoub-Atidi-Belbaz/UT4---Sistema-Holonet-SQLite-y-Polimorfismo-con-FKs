package ut4.sqlite.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad que representa un planeta en el sistema HoloNet.
 * Mapeo directamente contra la tabla 'planetas' en SQLite.
 *
 * @author Ayoub Atidi Belbaz
 */
@Entity
@Table(name = "planetas")
public class Planeta implements Serializable {

    // Clave primaria autogenerada en SQLite
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "planeta_id")
    private int id;

    @Column(name = "nombre", nullable = false, unique = true)
    private String nombre;

    @Column(name = "clima")
    private String clima;

    @Column(name = "afiliacion")
    private String afiliacion;

    // Relación 1 a N bidireccional con las naves que tienen este planeta como origen
    @OneToMany(mappedBy = "planetaOrigen", cascade = CascadeType.ALL)
    private List<Nave> naves = new ArrayList<>();

    public Planeta() {
    }

    public Planeta(String nombre, String clima, String afiliacion) {
        this.nombre = nombre;
        this.clima = clima;
        this.afiliacion = afiliacion;
    }

    public Planeta(int id, String nombre, String clima, String afiliacion) {
        this.id = id;
        this.nombre = nombre;
        this.clima = clima;
        this.afiliacion = afiliacion;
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

    public String getClima() {
        String resultado = this.clima;
        return resultado;
    }

    public void setClima(String clima) {
        this.clima = clima;
    }

    public String getAfiliacion() {
        String resultado = this.afiliacion;
        return resultado;
    }

    public void setAfiliacion(String afiliacion) {
        this.afiliacion = afiliacion;
    }

    public List<Nave> getNaves() {
        List<Nave> resultado = this.naves;
        return resultado;
    }

    public void setNaves(List<Nave> naves) {
        this.naves = naves;
    }

    @Override
    public String toString() {
        String resultado = "Planeta [ID=" + id + ", Nombre=" + nombre + ", Clima=" + clima + ", Afiliación=" + afiliacion + "]";
        return resultado;
    }
}
