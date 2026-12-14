package ua.sumdu.frameworks.catalog.core.port;

/**
 * Entry point of a storage implementation, found with java.util.ServiceLoader.
 * It lets the web module start the application without a compile-time dependency on persistence.
 */
public interface PersistenceProvider {

    CatalogRepositoryPort catalog();

    CommentRepositoryPort comments();

    String description();
}
