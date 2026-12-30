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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import org.junit.Assert;
import org.junit.Test;
import org.xerial.snappy.Snappy;
import org.xerial.snappy.SnappyError;
import org.xerial.snappy.SnappyErrorCode;
import org.xerial.snappy.SnappyInputStream;
import org.xerial.snappy.SnappyOutputStream;

/**
 * Tests array index validation in the bundled snappy-java.
 *
 * @see <a href="https://github.com/xerial/snappy-java/issues/671">snappy-java#671</a>
 * @see <a href="https://github.com/xerial/snappy-java/issues/513">snappy-java#513</a>
 */
public class SnappyBoundsCheckTest {
  @Test
  public void maxCompressedLengthOverflow() throws Exception {
    // 32 + n + n / 6 is Integer.MAX_VALUE for n = 1840700242
    Assert.assertEquals(Integer.MAX_VALUE, Snappy.maxCompressedLength(1840700242));
    try {
      Snappy.maxCompressedLength(1840700243);
      Assert.fail("expected SnappyError");
    } catch (SnappyError e) {
      Assert.assertEquals(SnappyErrorCode.TOO_LARGE_INPUT, e.errorCode);
    }
  }

  @Test(expected = IllegalArgumentException.class)
  public void maxCompressedLengthOfNegativeSize() throws Exception {
    Snappy.maxCompressedLength(-1);
  }

  @Test(expected = IllegalArgumentException.class)
  public void arrayCopyOutOfRange() throws Exception {
    Snappy.arrayCopy(new int[4], 0, 17, new byte[100], 0);
  }

  @Test(expected = IllegalArgumentException.class)
  public void outputStreamRawWriteOutOfRange() throws Exception {
    SnappyOutputStream out = new SnappyOutputStream(new ByteArrayOutputStream());
    out.rawWrite(new int[4], 0, 1024);
  }

  @Test(expected = IndexOutOfBoundsException.class)
  public void outputStreamWriteTypedArrayOutOfRange() throws Exception {
    SnappyOutputStream out = new SnappyOutputStream(new ByteArrayOutputStream());
    out.write(new long[4], 2, 3);
  }

  @Test(expected = IndexOutOfBoundsException.class)
  public void outputStreamWriteBytesOutOfRange() throws Exception {
    SnappyOutputStream out = new SnappyOutputStream(new ByteArrayOutputStream());
    out.write(new byte[10], 5, 10);
  }

  @Test(expected = IndexOutOfBoundsException.class)
  public void inputStreamReadTypedArrayOutOfRange() throws Exception {
    ByteArrayOutputStream compressed = new ByteArrayOutputStream();
    SnappyOutputStream out = new SnappyOutputStream(compressed);
    out.write(new int[100]);
    out.close();
    SnappyInputStream in =
        new SnappyInputStream(new ByteArrayInputStream(compressed.toByteArray()));
    in.read(new int[10], 5, 10);
  }

  @Test(expected = IllegalArgumentException.class)
  public void inputStreamRawReadOutOfRange() throws Exception {
    ByteArrayOutputStream compressed = new ByteArrayOutputStream();
    SnappyOutputStream out = new SnappyOutputStream(compressed);
    out.write(new int[100]);
    out.close();
    SnappyInputStream in =
        new SnappyInputStream(new ByteArrayInputStream(compressed.toByteArray()));
    in.rawRead(new int[10], 0, 400);
  }
}
