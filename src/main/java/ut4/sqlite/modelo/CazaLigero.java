package ut4.sqlite.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Subclase especializada en cazas ligeros.
 * Heredo de Nave y mapeo a su tabla propia 'cazas_ligeros'.
 *
 * @author Ayoub Atidi Belbaz
 */
@Entity
@Table(name = "cazas_ligeros")
// Uso PrimaryKeyJoinColumn para enlazar la PK caza_id con la PK nave_id de la tabla padre
@PrimaryKeyJoinColumn(name = "caza_id")
public class CazaLigero extends Nave {

    // Atributo específico exclusivo de los cazas
    @Column(name = "potencia_fuego", nullable = false)
    private int potenciaFuego;

    public CazaLigero() {
        super();
    }

    public CazaLigero(String nombre, String modelo, String estadoSistema, int potenciaFuego) {
        super(nombre, modelo, estadoSistema);
        this.potenciaFuego = potenciaFuego;
    }

    public CazaLigero(String nombre, String modelo, String estadoSistema, Planeta planetaOrigen, int potenciaFuego) {
        super(nombre, modelo, estadoSistema, planetaOrigen);
        this.potenciaFuego = potenciaFuego;
    }

    public int getPotenciaFuego() {
        int resultado = this.potenciaFuego;
        return resultado;
    }

    public void setPotenciaFuego(int potenciaFuego) {
        this.potenciaFuego = potenciaFuego;
    }

    @Override
    public String toString() {
        String origen = "Sin asignar";
        if (getPlanetaOrigen() != null) {
            origen = getPlanetaOrigen().getNombre();
        }
        String resultado = "CazaLigero [ID=" + getId() + ", Nombre=" + getNombre() 
                + ", Modelo=" + getModelo() + ", Estado=" + getEstadoSistema() 
                + ", PotenciaFuego=" + potenciaFuego + ", Planeta=" + origen + "]";
        return resultado;
    }
}
