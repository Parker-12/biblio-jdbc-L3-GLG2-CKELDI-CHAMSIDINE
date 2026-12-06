package sn.isi.biblio.support;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Fabrique de faux DAO sans bibliothèque externe : chaque méthode renvoie une valeur « vide »
 * (Optional vide, liste vide, 0, false) sauf celles qu'on redéfinit par son nom.
 */
public final class Stubs {

    private Stubs() {
    }

    public static <T> T of(Class<T> type, Map<String, Function<Object[], Object>> overrides) {
        InvocationHandler handler = (proxy, method, args) -> {
            Object[] arguments = args == null ? new Object[0] : args;
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> type.getSimpleName() + " (stub)";
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> proxy == arguments[0];
                };
            }
            Function<Object[], Object> override = overrides.get(method.getName());
            if (override != null) {
                return override.apply(arguments);
            }
            Class<?> returned = method.getReturnType();
            if (returned == Optional.class) {
                return Optional.empty();
            }
            if (returned == List.class) {
                return List.of();
            }
            if (returned == boolean.class) {
                return false;
            }
            if (returned == int.class) {
                return 0;
            }
            return null;
        };
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    public static <T> T of(Class<T> type) {
        return of(type, Map.of());
    }
}
