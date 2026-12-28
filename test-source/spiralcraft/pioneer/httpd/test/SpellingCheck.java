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

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import spiralcraft.servlet.kit.RequestPath;

/**
 * <p>For RequestPathTest.assy.xml: asks the test server for one thing by many
 *   spellings of its path, and gives those that were not answered as they
 *   should be, so that "" is good.
 * </p>
 */
public class SpellingCheck
{
  private static final int PORT=47180;

  /**
   * <p>The spellings of a page of a folder that do not get a reply with the
   *   expected text in its head. The folder is one name, without "/".
   * </p>
   */
  public static String notAnswered
    (String host,String context,String folder,String page,String expected)
    throws Exception
  {
    String encoded="%"+Integer.toHexString(folder.charAt(0))
      +folder.substring(1);
    String[] spellings
      ={context+"/"+folder+"/"+page
       ,context+"/"+encoded+"/"+page
       ,context+"/"+folder+"%2F"+page
       ,context+"/"+folder+"%2f"+page
       ,context+"%2F"+folder+"/"+page
       ,context+"//"+folder+"/"+page
       ,"/"+context+"/"+folder+"/"+page
       ,context+"/"+folder+"//"+page
       ,context+"/./"+folder+"/"+page
       ,context+"/x/../"+folder+"/"+page
       ,context+"/x/%2e%2E/"+folder+"/"+page
       ,context+"/x%2F..%2F"+folder+"/"+page
       ,context+"/x%2F%2F..%2F..%2F"+folder+"%2F"+page
       ,context+"/%2F"+folder+"/"+page
       ,"/../.."+context+"/"+folder+"/"+page
       };
    StringBuilder ret=new StringBuilder();
    for (String spelling: spellings)
    {
      if (!RawClient.head(false,PORT,"GET",host,spelling).contains(expected))
      { ret.append(spelling).append(' ');
      }
    }
    return ret.toString();
  }

  /**
   * <p>Whether a file is served under each of some names which have to be
   *   encoded, as it is and, on a site of pages, as a page: the names that
   *   are not served. The files are made in out/names.
   * </p>
   */
  public static String namesNotServed(String host)
    throws Exception
  {
    Path folder=Files.createDirectories(Paths.get("out","names"));
    StringBuilder ret=new StringBuilder();
    for (String name
        : new String[]
          {"a b","a%b","a%2Fb","a#b","a;b","a+b","caf\u00e9"
          ,"\ud83c\udfb8"
          }
        )
    {
      for (String type: new String[] {".html",".webui"})
      {
        Files.write(folder.resolve(name+type),"the file".getBytes("US-ASCII"));
        if (!RawClient.body
              (PORT,"GET",host,"/names/"+RequestPath.encode(name+type))
                .contains("the file")
           )
        { ret.append(name).append(type).append(' ');
        }
      }

      // The first file of a folder with that name
      Files.write
        (Files.createDirectories(folder.resolve("in "+name))
          .resolve("index.html")
        ,"the file".getBytes("US-ASCII")
        );
      if (!RawClient.body
            (PORT,"GET",host,"/names/"+RequestPath.encode("in "+name)+"/")
              .contains("the file")
         )
      { ret.append("in ").append(name).append("/ ");
      }
    }
    return ret.toString();
  }

  /**
   * <p>The spellings of a hidden file's address which do not get a 404, from
   *   a FileServlet with its default hidden paths, and the ordinary files
   *   beside it which are not served. The files are made in out/hidden.
   * </p>
   */
  public static String hiddenFilesServed(String host)
    throws Exception
  {
    Path folder=Paths.get("out","hidden");
    Files.createDirectories(folder.resolve(".svn"));
    Files.write(folder.resolve(".svn").resolve("entries"),new byte[] {'x'});
    Files.write(folder.resolve(".svnignore"),new byte[] {'x'});

    String ret=notAnswered(host,"/hidden",".svn","entries","HTTP/1.1 404");
    if (!RawClient.head(false,47180,"GET",host,"/hidden/.svnignore")
          .startsWith("HTTP/1.1 200")
       )
    { ret+="not served: .svnignore; ";
    }
    return ret;
  }
}
