package util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.Map;

/**
 *
 * @author Ushizou
 */
public class JPAUtil {

    private static final String URL = "jdbc:h2:./data/agenda";

    private static final EntityManagerFactory EMF = criarFabrica();

    private JPAUtil() {
    }

    private static EntityManagerFactory criarFabrica() {
        MigracaoBanco.antes(URL);   // conserta bancos de versoes antigas (com backup)
        EntityManagerFactory fabrica = Persistence.createEntityManagerFactory(
                "agendaPU", Map.of("jakarta.persistence.jdbc.url", URL));
        MigracaoBanco.depois(URL);
        return fabrica;
    }

    public static EntityManager criarEntityManager() {
        return EMF.createEntityManager();
    }

    public static void fechar() {
        EMF.close();
    }
}
