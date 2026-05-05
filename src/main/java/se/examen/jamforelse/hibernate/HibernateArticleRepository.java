package se.examen.jamforelse.hibernate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import se.examen.jamforelse.domain.Article;

import java.util.List;
import java.util.Objects;

/**
 * Hibernate (JPA) – motsvarande operationer som {@link se.examen.jamforelse.jdbc.JdbcArticleRepository}.
 */
public class HibernateArticleRepository implements AutoCloseable {

    private static final int BATCH_FLUSH_EVERY = 50;

    private final EntityManagerFactory emf;
    private final EntityManager em;

    public HibernateArticleRepository() {
        this.emf = Persistence.createEntityManagerFactory("examenPU");
        this.em = emf.createEntityManager();
    }

    public void insertBatch(List<Article> articles) {
        Objects.requireNonNull(articles, "articles");
        EntityTransaction tx = em.getTransaction();
        tx.begin();
        try {
            for (int i = 0; i < articles.size(); i++) {
                em.persist(articles.get(i));
                if ((i + 1) % BATCH_FLUSH_EVERY == 0) {
                    em.flush();
                    em.clear();
                }
            }
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }

    public List<Article> findAll() {
        return em.createQuery("select a from Article a", Article.class).getResultList();
    }

    public Article findById(long id) {
        return em.find(Article.class, id);
    }

    public void clearAll() {
        EntityTransaction tx = em.getTransaction();
        tx.begin();
        try {
            em.createQuery("delete from Article").executeUpdate();
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        }
    }

    @Override
    public void close() {
        if (em.isOpen()) {
            em.close();
        }
        if (emf.isOpen()) {
            emf.close();
        }
    }
}
