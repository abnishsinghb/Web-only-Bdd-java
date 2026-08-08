package com.photon.webautomation.core.context;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.exceptions.FrameworkException;

import java.util.EnumMap;
import java.util.Map;

/**
 * A TYPED KEY/VALUE STORE, SCOPED TO ONE SCENARIO.
 *
 * This is how data flows between step definition CLASSES within a scenario:
 * a booking id created in a @Given (api layer) is read in a @Then (db layer).
 *
 * Because PicoContainer creates the owning TestContext once per scenario, this
 * map is automatically isolated per thread and there is nothing to reset between
 * scenarios. Contrast with the common (broken) alternative - a static HashMap -
 * which leaks data across scenarios and makes parallel runs produce nonsense.
 *
 * Not a ConcurrentHashMap on purpose: one scenario == one thread. If this ever
 * needed to be concurrent, that would be a design smell worth investigating.
 */
public class ScenarioContext {

    private final Map<ContextKey, Object> store = new EnumMap<>(ContextKey.class);

    public void set(ContextKey key, Object value) {
        store.put(key, value);
    }

    public <T> T get(ContextKey key, Class<T> type) {
        Object value = store.get(key);
        if (value == null) {
            throw new FrameworkException("No value in scenario context for key '" + key
                    + "'. Did an earlier step fail to set it?");
        }
        if (!type.isInstance(value)) {
            throw new FrameworkException("Scenario context key '" + key + "' holds a "
                    + value.getClass().getSimpleName() + ", not a " + type.getSimpleName());
        }
        return type.cast(value);
    }

    public boolean contains(ContextKey key) {
        return store.containsKey(key);
    }

    public void clear() {
        store.clear();
    }
}
