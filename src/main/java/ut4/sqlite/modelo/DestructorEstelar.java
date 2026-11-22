package ut4.sqlite.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Subclase especializada en destructores estelares.
 * Heredo de Nave y mapeo a su tabla propia 'destructores_estelares'.
 *
 * @author Ayoub Atidi Belbaz
 */
@Entity
@Table(name = "destructores_estelares")
// Enlazo la PK destructor_id con la PK nave_id de la tabla naves
@PrimaryKeyJoinColumn(name = "destructor_id")
public class DestructorEstelar extends Nave {

    // Atributo específico exclusivo de los destructores
    @Column(name = "capacidad_escudos", nullable = false)
    private int capacidadEscudos;

    public DestructorEstelar() {
        super();
    }

    public DestructorEstelar(String nombre, String modelo, String estadoSistema, int capacidadEscudos) {
        super(nombre, modelo, estadoSistema);
        this.capacidadEscudos = capacidadEscudos;
    }

    public DestructorEstelar(String nombre, String modelo, String estadoSistema, Planeta planetaOrigen, int capacidadEscudos) {
        super(nombre, modelo, estadoSistema, planetaOrigen);
        this.capacidadEscudos = capacidadEscudos;
    }

    public int getCapacidadEscudos() {
        int resultado = this.capacidadEscudos;
        return resultado;
    }

    public void setCapacidadEscudos(int capacidadEscudos) {
        this.capacidadEscudos = capacidadEscudos;
    }

    @Override
    public String toString() {
        String origen = "Sin asignar";
        if (getPlanetaOrigen() != null) {
            origen = getPlanetaOrigen().getNombre();
        }
        String resultado = "DestructorEstelar [ID=" + getId() + ", Nombre=" + getNombre() 
                + ", Modelo=" + getModelo() + ", Estado=" + getEstadoSistema() 
                + ", CapacidadEscudos=" + capacidadEscudos + ", Planeta=" + origen + "]";
        return resultado;
    }
}
