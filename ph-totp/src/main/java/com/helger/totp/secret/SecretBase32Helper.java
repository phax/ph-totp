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

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;

import com.helger.annotation.concurrent.Immutable;
import com.helger.annotation.style.PresentForCodeCoverage;
import com.helger.base.codec.DecodeException;
import com.helger.base.codec.impl.Base32Codec;
import com.helger.base.enforce.ValueEnforcer;

/**
 * Base32 (RFC 4648) encoding and decoding of TOTP shared secrets.
 * <p>
 * Encoding produces upper case characters <code>A-Z</code> and <code>2-7</code>, padded with
 * <code>=</code> to a multiple of 8 characters - byte for byte the same output as the Apache
 * Commons Codec encoder used before version 2.2.0, so that all secrets ever created by this library
 * can be decoded.
 * <p>
 * Decoding is strict: before decoding, all whitespace is removed and the secret is converted to
 * upper case, because authenticator apps often display secrets in lower case and in groups. Any
 * other character outside the Base32 alphabet results in a {@link DecodeException} instead of a
 * silently different key.
 *
 * @author Philip Helger
 * @since 2.2.0
 */
@NullMarked
@Immutable
public final class SecretBase32Helper
{
  // Only used for encoding and decoding, which do not modify the codec
  private static final Base32Codec CODEC = new Base32Codec ();

  @PresentForCodeCoverage
  private static final SecretBase32Helper INSTANCE = new SecretBase32Helper ();

  private SecretBase32Helper ()
  {}

  /**
   * Base32 encode the passed secret bytes.
   *
   * @param aSecret
   *        The secret bytes. May not be <code>null</code>.
   * @return The upper case, padded Base32 representation. Never <code>null</code>.
   */
  @NonNull
  public static String getEncoded (final byte @NonNull [] aSecret)
  {
    ValueEnforcer.notNull (aSecret, "Secret");
    return new String (CODEC.getEncoded (aSecret), StandardCharsets.US_ASCII);
  }

  /**
   * Get the normalised form of a Base32 secret: all whitespace removed and converted to upper case.
   *
   * @param sSecret
   *        The Base32 secret as entered or stored. May not be <code>null</code>.
   * @return The normalised secret. Never <code>null</code>.
   */
  @NonNull
  public static String getNormalised (@NonNull final String sSecret)
  {
    ValueEnforcer.notNull (sSecret, "Secret");
    final StringBuilder aSB = new StringBuilder (sSecret.length ());
    for (int i = 0; i < sSecret.length (); ++i)
    {
      final char c = sSecret.charAt (i);
      if (!Character.isWhitespace (c))
        aSB.append (c);
    }
    return aSB.toString ().toUpperCase (Locale.ROOT);
  }

  /**
   * Get the normalised form of a Base32 secret without the trailing <code>=</code> padding, as
   * recommended for the <code>secret</code> parameter of <code>otpauth://</code> URIs. Decoding the
   * result gives the same bytes as decoding the original secret.
   *
   * @param sSecret
   *        The Base32 secret as entered or stored. May not be <code>null</code>.
   * @return The normalised secret without padding. Never <code>null</code>.
   */
  @NonNull
  public static String getNormalisedWithoutPadding (@NonNull final String sSecret)
  {
    final String sNormalised = getNormalised (sSecret);
    int nEnd = sNormalised.length ();
    while (nEnd > 0 && sNormalised.charAt (nEnd - 1) == '=')
      nEnd--;
    return sNormalised.substring (0, nEnd);
  }

  /**
   * Decode a Base32 secret. The secret is normalised first (see {@link #getNormalised(String)}).
   * Padding is optional.
   *
   * @param sSecret
   *        The Base32 secret. May not be <code>null</code>.
   * @return The decoded secret bytes. Never <code>null</code> but maybe empty.
   * @throws DecodeException
   *         If the secret contains characters outside the Base32 alphabet or has an invalid length.
   */
  public static byte @NonNull [] getDecoded (@NonNull final String sSecret)
  {
    final byte [] aEncoded = getNormalised (sSecret).getBytes (StandardCharsets.US_ASCII);
    return CODEC.getDecoded (aEncoded);
  }
}
