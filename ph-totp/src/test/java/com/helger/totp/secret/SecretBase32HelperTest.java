/*
 * Copyright (C) 2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Forked from samdjstevens/java-totp (Sam Stevens, MIT License); see NOTICE.txt.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.totp.secret;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Locale;

import org.apache.commons.codec.binary.Base32;
import org.junit.Test;

import com.helger.base.codec.DecodeException;

/**
 * Test class for {@link SecretBase32Helper}.
 *
 * @author Philip Helger
 */
public final class SecretBase32HelperTest
{
  private static final int MAX_BYTES = 100;
  private static final int RUNS_PER_LENGTH = 50;

  @Test
  public void testRfc4648Vectors ()
  {
    final String [] [] aVectors = { { "", "" },
                                    { "f", "MY======" },
                                    { "fo", "MZXQ====" },
                                    { "foo", "MZXW6===" },
                                    { "foob", "MZXW6YQ=" },
                                    { "fooba", "MZXW6YTB" },
                                    { "foobar", "MZXW6YTBOI======" } };
    for (final String [] aVector : aVectors)
    {
      final byte [] aBytes = aVector[0].getBytes (StandardCharsets.US_ASCII);
      assertEquals (aVector[1], SecretBase32Helper.getEncoded (aBytes));
      assertArrayEquals (aBytes, SecretBase32Helper.getDecoded (aVector[1]));
    }
  }

  /**
   * Secrets created by versions before 2.2.0 (encoded with Apache Commons Codec) must decode to the
   * same key, and new secrets must be identical to what Commons Codec would have created.
   */
  @Test
  public void testCompatibleWithCommonsCodec ()
  {
    final Base32 aCommons = new Base32 ();
    final SecureRandom aRandom = new SecureRandom ();
    for (int nLen = 0; nLen <= MAX_BYTES; ++nLen)
      for (int nRun = 0; nRun < RUNS_PER_LENGTH; ++nRun)
      {
        final byte [] aBytes = new byte [nLen];
        aRandom.nextBytes (aBytes);

        final String sCommons = aCommons.encodeAsString (aBytes);
        final String sOwn = SecretBase32Helper.getEncoded (aBytes);
        assertEquals (sCommons, sOwn);

        // Old secrets decode with the new code
        assertArrayEquals (aBytes, SecretBase32Helper.getDecoded (sCommons));
        // New secrets decode with the old code
        assertArrayEquals (aBytes, aCommons.decode (sOwn));

        // Variants an authenticator app or a user may show or enter
        final String sUnpadded = sOwn.replace ("=", "");
        assertArrayEquals (aBytes, SecretBase32Helper.getDecoded (sUnpadded));
        assertArrayEquals (aBytes, SecretBase32Helper.getDecoded (sUnpadded.toLowerCase (Locale.ROOT)));
        assertArrayEquals (aBytes, SecretBase32Helper.getDecoded (sUnpadded.replaceAll ("(.{4})", "$1 ")));
      }
  }

  @Test
  public void testNormalised ()
  {
    assertEquals ("JBSWY3DPEHPK3PXP", SecretBase32Helper.getNormalised ("jbsw y3dp\tehpk\n3pxp "));
    assertEquals ("", SecretBase32Helper.getNormalised (" "));
  }

  @Test
  public void testInvalidCharactersAreRejected ()
  {
    // Commons Codec silently drops such characters and returns a different key
    for (final String sSecret : new String [] { "JBSWY3DPEHPK3PX!", "JBSWY3DP-EHPK3PXP", "JBSWY3DPEHPK3PX0", "JBSWY3DPEHPK3PXÄ" })
      try
      {
        SecretBase32Helper.getDecoded (sSecret);
        fail (sSecret);
      }
      catch (final DecodeException ex)
      {
        // expected
      }
  }

  @Test
  public void testInvalidLengthIsRejected ()
  {
    // 1, 3 and 6 trailing characters can never be the result of an encoding
    for (final String sSecret : new String [] { "A", "ABC", "ABCDEF", "JBSWY3DPA" })
      try
      {
        SecretBase32Helper.getDecoded (sSecret);
        fail (sSecret);
      }
      catch (final DecodeException ex)
      {
        // expected
      }
  }
}
