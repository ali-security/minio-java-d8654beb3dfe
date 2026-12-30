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

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.InetSocketAddress;
import org.junit.Assert;
import org.junit.Test;

/**
 * Tests {@link InetSocketAddress} (de)serialization by the bundled jackson-databind.
 *
 * @see <a href="https://github.com/FasterXML/jackson-databind/issues/5951">databind#5951</a>
 * @see <a href="https://github.com/FasterXML/jackson-databind/issues/6185">databind#6185</a>
 */
public class JacksonInetSocketAddressTest {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static String q(String str) {
    return '"' + str + '"';
  }

  @Test
  public void testInetSocketAddressDeserialization() throws IOException {
    InetSocketAddress address = MAPPER.readValue(q("127.0.0.1"), InetSocketAddress.class);
    Assert.assertEquals("127.0.0.1", address.getHostName());

    InetSocketAddress ip6 =
        MAPPER.readValue(q("2001:db8:85a3:8d3:1319:8a2e:370:7348"), InetSocketAddress.class);
    Assert.assertEquals("2001:db8:85a3:8d3:1319:8a2e:370:7348", ip6.getHostName());

    InetSocketAddress ip6port =
        MAPPER.readValue(q("[2001:db8:85a3:8d3:1319:8a2e:370:7348]:443"), InetSocketAddress.class);
    Assert.assertEquals("[2001:db8:85a3:8d3:1319:8a2e:370:7348]", ip6port.getHostName());
    Assert.assertEquals(443, ip6port.getPort());

    final String host = "google.com";
    address = MAPPER.readValue(q(host), InetSocketAddress.class);
    Assert.assertEquals(host, address.getHostName());

    final String hostAndPort = host + ":80";
    address = MAPPER.readValue(q(hostAndPort), InetSocketAddress.class);
    Assert.assertEquals(host, address.getHostName());
    Assert.assertEquals(80, address.getPort());

    // [databind#5951]: should NOT resolve address
    address = MAPPER.readValue(q("localhost:9999"), InetSocketAddress.class);
    Assert.assertTrue(
        "`InetSocketAddress` resolved localhost during deserialization: " + address,
        address.isUnresolved());
  }

  @Test
  public void testInetSocketAddressSerialization() throws IOException {
    Assert.assertEquals(
        q("127.0.0.1:8080"), MAPPER.writeValueAsString(new InetSocketAddress("127.0.0.1", 8080)));
    Assert.assertEquals(
        q("127.0.0.1:8080"),
        MAPPER.writeValueAsString(InetSocketAddress.createUnresolved("127.0.0.1", 8080)));
    Assert.assertEquals(
        q("google.com:6667"), MAPPER.writeValueAsString(new InetSocketAddress("google.com", 6667)));
    Assert.assertEquals(
        q("google.com:6667"),
        MAPPER.writeValueAsString(InetSocketAddress.createUnresolved("google.com", 6667)));
    Assert.assertEquals(
        q("[2001:db8:85a3:8d3:1319:8a2e:370:7348]:443"),
        MAPPER.writeValueAsString(
            new InetSocketAddress("2001:db8:85a3:8d3:1319:8a2e:370:7348", 443)));
  }

  // [databind#6185]: unresolved IPv6 literal must be bracketed like resolved one
  @Test
  public void testInetSocketAddressIPv6Unresolved() throws IOException {
    Assert.assertEquals(
        q("[2001:db8::1]:443"),
        MAPPER.writeValueAsString(InetSocketAddress.createUnresolved("2001:db8::1", 443)));
    // if host name is stored with brackets, must not bracket twice
    Assert.assertEquals(
        q("[2001:db8::1]:443"),
        MAPPER.writeValueAsString(InetSocketAddress.createUnresolved("[2001:db8::1]", 443)));
    // and IPv6 value read by Jackson must survive a full round-trip with port intact
    InetSocketAddress addr = MAPPER.readValue(q("[2001:db8::1]:443"), InetSocketAddress.class);
    String json = MAPPER.writeValueAsString(addr);
    Assert.assertEquals(q("[2001:db8::1]:443"), json);
    InetSocketAddress result = MAPPER.readValue(json, InetSocketAddress.class);
    Assert.assertEquals(addr.getHostName(), result.getHostName());
    Assert.assertEquals(443, result.getPort());
  }
}
