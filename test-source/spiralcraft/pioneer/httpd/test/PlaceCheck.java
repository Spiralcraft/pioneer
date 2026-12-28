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

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import spiralcraft.vfs.Resolver;
import spiralcraft.vfs.Resource;

/**
 * <p>For PlaceStartTest.assy.xml: what the Place of each test site did when
 *   the server started. A site goes by the name of its data folder in out,
 *   "place-added" for one.
 * </p>
 */
public class PlaceCheck
{
  private static final Map<String,String> EVENTS
    =new ConcurrentHashMap<String,String>();

  /**
   * <p>Called by the Place of a site when it has done something.
   * </p>
   */
  public static boolean record(String event)
    throws IOException
  {
    EVENTS.merge(site(),event,(before,next) -> before+","+next);
    return true;
  }

  /**
   * <p>Called by the Place of a site when it has started: adds whether the
   *   data of its store is there.
   * </p>
   */
  public static boolean recordStart()
    throws IOException
  {
    Resource data
      =Resolver.getInstance().resolve
        ("context://data/things.store/PlaceThing.data.xml");
    return record(data.exists()?"started with data":"started");
  }

  /**
   * <p>What has been recorded for a site, or "nothing".
   * </p>
   */
  public static String events(String site)
  { return EVENTS.getOrDefault(site,"nothing");
  }

  private static String site()
    throws IOException
  {
    String path
      =Resolver.getInstance().resolve("context://data/").getURI().getPath();
    String[] names=path.split("/");
    return names[names.length-1];
  }
}
