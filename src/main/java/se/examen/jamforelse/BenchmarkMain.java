package se.examen.jamforelse;

import se.examen.jamforelse.domain.Article;
import se.examen.jamforelse.hibernate.HibernateArticleRepository;
import se.examen.jamforelse.jdbc.JdbcArticleRepository;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Enkel körbar jämförelse av insättning och läsning – underlag till rapport (prestanda).
 */
public final class BenchmarkMain {

    private static final String JDBC_URL = "jdbc:h2:mem:jdbcbench;DB_CLOSE_DELAY=-1";
    private static final int ROW_COUNT = 10_000;

    private BenchmarkMain() {
    }

    public static void main(String[] args) throws Exception {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : ROW_COUNT;
        System.out.println("Antal rader: " + n);
        System.out.println();

        runJdbc(n);
        System.out.println();
        runHibernate(n);
    }

    private static void runJdbc(int n) throws Exception {
        List<Article> data = JdbcArticleRepository.sampleArticles(n);
        try (JdbcArticleRepository repo = new JdbcArticleRepository(JDBC_URL)) {
            long t0 = System.nanoTime();
            repo.insertBatch(data);
            long insertMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);

            t0 = System.nanoTime();
            List<Article> all = repo.findAll();
            long selectMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);

            System.out.println("JDBC");
            System.out.println("  insertBatch: " + insertMs + " ms");
            System.out.println("  findAll:     " + selectMs + " ms (rader: " + all.size() + ")");
        }
    }

    private static void runHibernate(int n) {
        List<Article> data = JdbcArticleRepository.sampleArticles(n);
        try (HibernateArticleRepository repo = new HibernateArticleRepository()) {
            long t0 = System.nanoTime();
            repo.insertBatch(data);
            long insertMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);

            t0 = System.nanoTime();
            List<Article> all = repo.findAll();
            long selectMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);

            System.out.println("Hibernate (JPA)");
            System.out.println("  insertBatch: " + insertMs + " ms");
            System.out.println("  findAll:     " + selectMs + " ms (rader: " + all.size() + ")");
        }
    }
}
