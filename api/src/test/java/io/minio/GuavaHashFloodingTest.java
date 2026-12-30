/*
 * MinIO Java SDK for Amazon S3 Compatible Cloud Storage,
 * (C) 2026 MinIO, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.minio;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import org.junit.Assert;
import org.junit.Test;

/**
 * Tests hash flooding resistance of the bundled Guava HashBiMap and LinkedHashMultimap.
 *
 * @see <a
 *     href="https://github.com/google/guava/commit/7cd44b3506796c329f450e053673b74bed9db108">guava
 *     7cd44b35</a>
 */
public class GuavaHashFloodingTest {
  private static final int SIZE = 100_000;

  /** Comparable key whose instances all share one hash code. */
  private static final class Colliding implements Comparable<Colliding> {
    private final int id;

    Colliding(int id) {
      this.id = id;
    }

    @Override
    public int hashCode() {
      return 0;
    }

    @Override
    public boolean equals(Object o) {
      return o instanceof Colliding && ((Colliding) o).id == id;
    }

    @Override
    public int compareTo(Colliding o) {
      return Integer.compare(id, o.id);
    }
  }

  @Test(timeout = 60_000)
  public void hashBiMapCollidingKeys() {
    BiMap<Colliding, Integer> map = HashBiMap.create();
    for (int i = 0; i < SIZE; i++) {
      map.put(new Colliding(i), i);
    }
    Assert.assertEquals(SIZE, map.size());
    for (int i = 0; i < SIZE; i++) {
      Assert.assertEquals(Integer.valueOf(i), map.get(new Colliding(i)));
    }
    for (int i = 0; i < SIZE; i += 2) {
      map.remove(new Colliding(i));
    }
    Assert.assertEquals(SIZE / 2, map.size());
    Assert.assertNull(map.get(new Colliding(0)));
    Assert.assertEquals(new Colliding(1), map.inverse().get(1));
  }

  @Test(timeout = 60_000)
  public void hashBiMapCollidingValues() {
    BiMap<Integer, Colliding> map = HashBiMap.create();
    for (int i = 0; i < SIZE; i++) {
      map.put(i, new Colliding(i));
    }
    Assert.assertEquals(SIZE, map.size());
    for (int i = 0; i < SIZE; i++) {
      Assert.assertEquals(Integer.valueOf(i), map.inverse().get(new Colliding(i)));
    }
  }

  @Test(timeout = 60_000)
  public void linkedHashMultimapCollidingValues() {
    Multimap<String, Colliding> multimap = LinkedHashMultimap.create();
    for (int i = 0; i < SIZE; i++) {
      multimap.put("key", new Colliding(i));
    }
    Assert.assertEquals(SIZE, multimap.size());
    for (int i = 0; i < SIZE; i++) {
      Assert.assertTrue(multimap.containsEntry("key", new Colliding(i)));
    }
    int expected = 0;
    for (Colliding c : multimap.get("key")) {
      Assert.assertEquals(new Colliding(expected++), c);
    }
  }
}
