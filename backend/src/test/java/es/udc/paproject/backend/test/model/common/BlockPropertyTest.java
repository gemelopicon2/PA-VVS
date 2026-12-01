package es.udc.paproject.backend.test.model.common;

import es.udc.paproject.backend.model.services.Block;
import net.jqwik.api.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BlockPropertyTest {

    @Property
    @Label("Datos Aleatorios: equals é reflexivo")
    void equalsIsReflexive(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block = new Block<>(items, existMoreItems);

        assertEquals(block, block);
    }

    @Property
    @Label("Datos Aleatorios: bloques cos mesmos datos son iguais e teñen o mesmo hashCode")
    void sameDataImpliesEqualsAndSameHashCode(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block1 = new Block<>(items, existMoreItems);
        Block<String> block2 = new Block<>(copy(items), existMoreItems);

        assertEquals(block1, block2);
        assertEquals(block2, block1);
        assertEquals(block1.hashCode(), block2.hashCode());
    }

    @Property
    @Label("Datos Aleatorios: equals é simétrico")
    void equalsIsSymmetric(@ForAll("items") List<String> items1, @ForAll boolean existMoreItems1,
                           @ForAll("items") List<String> items2, @ForAll boolean existMoreItems2) {
        Block<String> block1 = new Block<>(items1, existMoreItems1);
        Block<String> block2 = new Block<>(items2, existMoreItems2);

        assertEquals(block1.equals(block2), block2.equals(block1));
    }

    @Property
    @Label("Datos Aleatorios: equals é transitivo")
    void equalsIsTransitive(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block1 = new Block<>(items, existMoreItems);
        Block<String> block2 = new Block<>(copy(items), existMoreItems);
        Block<String> block3 = new Block<>(copy(items), existMoreItems);

        assertTrue(block1.equals(block2) && block2.equals(block3));
        assertEquals(block1, block3);
    }

    @Property
    @Label("Datos Aleatorios: distinto existMoreItems implica bloques distintos")
    void differentExistMoreItemsAreNotEqual(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block1 = new Block<>(items, existMoreItems);
        Block<String> block2 = new Block<>(copy(items), !existMoreItems);

        assertNotEquals(block1, block2);
        assertNotEquals(block1.hashCode(), block2.hashCode());
    }

    @Property
    @Label("Datos Aleatorios: distintos items implican bloques distintos")
    void differentItemsAreNotEqual(@ForAll("items") List<String> items1, @ForAll("items") List<String> items2,
                                   @ForAll boolean existMoreItems) {
        Assume.that(items1 == null ? items2 != null : !items1.equals(items2));

        Block<String> block1 = new Block<>(items1, existMoreItems);
        Block<String> block2 = new Block<>(items2, existMoreItems);

        assertNotEquals(block1, block2);
        assertNotEquals(block2, block1);
    }

    @Property
    @Label("Datos Aleatorios: un bloque nunca é igual a null nin a un obxecto doutra clase")
    void notEqualToNullOrOtherClass(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block = new Block<>(items, existMoreItems);

        assertFalse(block.equals(null));
        assertFalse(block.equals(items));
    }

    @Property
    @Label("Datos Aleatorios: hashCode é consistente entre chamadas")
    void hashCodeIsConsistent(@ForAll("items") List<String> items, @ForAll boolean existMoreItems) {
        Block<String> block = new Block<>(items, existMoreItems);

        assertEquals(block.hashCode(), block.hashCode());
    }

    @Provide
    Arbitrary<List<String>> items() {
        return Arbitraries.strings().alpha().ofMaxLength(3)
                .list().ofMaxSize(4)
                .injectNull(0.2);
    }

    private List<String> copy(List<String> items) {
        return items == null ? null : new ArrayList<>(items);
    }
}
