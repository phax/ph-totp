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
package com.helger.totp;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.concurrent.Immutable;

/**
 * Contains the version of the ph-totp library.
 *
 * @author Philip Helger
 * @since 2.2.0
 */
@Immutable
public final class CTotpVersion
{
  /** Current version - from properties file */
  public static final String BUILD_VERSION;
  /** Build timestamp - from properties file */
  public static final String BUILD_TIMESTAMP;

  private static final Logger LOGGER = LoggerFactory.getLogger (CTotpVersion.class);

  static
  {
    String sProjectVersion = null;
    String sProjectTimestamp = null;
    try (final InputStream aIS = CTotpVersion.class.getClassLoader ().getResourceAsStream ("ph-totp-version.properties"))
    {
      if (aIS != null)
      {
        final Properties aProps = new Properties ();
        aProps.load (new InputStreamReader (aIS, StandardCharsets.UTF_8));
        sProjectVersion = aProps.getProperty ("version");
        sProjectTimestamp = aProps.getProperty ("timestamp");
      }
    }
    catch (final IOException ex)
    {
      // Handled below
    }
    if (sProjectVersion == null)
    {
      sProjectVersion = "undefined";
      LOGGER.error ("Failed to load ph-totp version number. If that happens during development, please rebuild the project.");
    }
    BUILD_VERSION = sProjectVersion;
    if (sProjectTimestamp == null)
    {
      sProjectTimestamp = "undefined";
      LOGGER.error ("Failed to load ph-totp timestamp. If that happens during development, please rebuild the project.");
    }
    BUILD_TIMESTAMP = sProjectTimestamp;
  }

  private CTotpVersion ()
  {}
}
