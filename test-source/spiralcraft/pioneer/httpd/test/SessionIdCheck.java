//
// Copyright (c) 2026 Michael Toth
// Spiralcraft Inc., All Rights Reserved
//
// This package is part of the Spiralcraft project and is licensed under
// a multiple-license framework.
//
// You may not use this file except in compliance with the terms found in the
// SPIRALCRAFT-LICENSE.txt file at the top of this distribution, or available
// at http://www.spiralcraft.org/licensing/SPIRALCRAFT-LICENSE.txt.
//
// Unless otherwise agreed to in writing, this software is distributed on an
// "AS IS" basis, WITHOUT WARRANTY OF ANY KIND, either express or implied.
//
package spiralcraft.pioneer.httpd.test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import spiralcraft.pioneer.httpd.RandomSessionId;

/**
 * <p>Checks of RandomSessionId, for SessionIdTest.assy.xml.
 * </p>
 */
public class SessionIdCheck
{
  /**
   * <p>Whether RandomSessionId has a random source, and every one it has is
   *   a SecureRandom. That an id cannot be predicted does not show in the
   *   ids, so the source itself is checked.
   * </p>
   */
  public static boolean sourceIsSecure()
    throws Exception
  {
    boolean found=false;
    for (Field field: RandomSessionId.class.getDeclaredFields())
    {
      if (Modifier.isStatic(field.getModifiers())
          && Random.class.isAssignableFrom(field.getType())
          )
      {
        field.setAccessible(true);
        if (!(field.get(null) instanceof SecureRandom))
        { return false;
        }
        found=true;
      }
    }
    return found;
  }

  /**
   * <p>Whether a number of ids are all different, each 20 capital letters
   *   and digits, the form cookies and URLs already carry.
   * </p>
   */
  public static boolean idsAreWellFormed(int count)
  {
    Set<String> ids=new HashSet<String>();
    for (int i=0;i<count;i++)
    {
      String id=RandomSessionId.nextId();
      if (!id.matches("[A-Z0-9]{20}") || !ids.add(id))
      { return false;
      }
    }
    return true;
  }
}
