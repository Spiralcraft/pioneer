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
import java.io.InputStream;
import java.io.InterruptedIOException;

import spiralcraft.pioneer.httpd.DebugSettings;
import spiralcraft.pioneer.httpd.ServerInputStream;

/**
 * <p>How a ServerInputStream holds a request head to its time, for
 *   HeadLimitTest.assy.xml: over a stream which gives a byte at a time, so
 *   the test need not wait for the server's own limit.
 * </p>
 */
public class HeadInputCheck
{
  private static final int MAX_BYTES=1000;
  private static final int MAX_MS=1000;
  private static final String LINE="GET / HTTP/1.1\r\n";

  /**
   * <p>A line read with these waits, in milliseconds, before its first byte
   *   and before each other one, or "too long".
   * </p>
   */
  public static String line(int firstWait,int nextWait)
    throws IOException
  {
    ServerInputStream in=open(LINE,firstWait,nextWait);
    try
    { return in.readAsciiLine();
    }
    catch (InterruptedIOException x)
    { return "too long";
    }
  }

  /**
   * <p>What is read after the head has ended, with this wait before each byte.
   * </p>
   */
  public static String body(int nextWait)
    throws IOException
  {
    ServerInputStream in=open("body",0,nextWait);
    int first=in.read();
    in.endHead();
    return (char) first+new String(in.readAllBytes());
  }

  private static ServerInputStream open
    (String content,int firstWait,int nextWait)
  {
    ServerInputStream in=new ServerInputStream(new DebugSettings());
    in.start(new SlowStream(content.getBytes(),firstWait,nextWait));
    in.startHead(MAX_BYTES,MAX_MS);
    return in;
  }

  private static class SlowStream
    extends InputStream
  {
    private final byte[] content;
    private final int firstWait;
    private final int nextWait;
    private int pos;

    SlowStream(byte[] content,int firstWait,int nextWait)
    {
      this.content=content;
      this.firstWait=firstWait;
      this.nextWait=nextWait;
    }

    @Override
    public int read()
      throws IOException
    {
      if (pos==content.length)
      { return -1;
      }
      try
      { Thread.sleep(pos==0?firstWait:nextWait);
      }
      catch (InterruptedException x)
      { throw new IOException(x);
      }
      return content[pos++];
    }

    @Override
    public int read(byte[] b,int start,int len)
      throws IOException
    {
      int val=read();
      if (val<0)
      { return -1;
      }
      b[start]=(byte) val;
      return 1;
    }
  }
}
