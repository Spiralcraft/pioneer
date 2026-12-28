//
// Copyright (c) 1998,2008 Michael Toth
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

package spiralcraft.pioneer.httpd;

import java.io.InputStream;
import java.io.IOException;
import java.io.BufferedInputStream;
import java.io.FilterInputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;

import spiralcraft.vfs.StreamUtil;
import spiralcraft.io.NullOutputStream;
import spiralcraft.log.ClassLog;

import javax.servlet.ServletInputStream;

/**
 * Implementation of the abstract ServerInputStream
 */
public final class ServerInputStream
  extends ServletInputStream
{
  private static final ClassLog log
    =ClassLog.getInstance(ServerInputStream.class);
//  private final HttpServer server;
  
  private InputStream _raw;
  private InputStream _in;

  private byte[] _byteBuffer=new byte[256];
  private char[] _charBuffer=new char[256];
  private int _count=0; 
  private OutputStream _trace;
  private final boolean debugIO;

  private boolean _inHead;
  private int _maxHeadBytes;
  private long _maxHeadNanos;
  private boolean _headStarted;
  private long _headDeadline;

  private boolean _inBody;
  private long _bodyGraceNanos;
  private int _bodyBytesPerSecond;
  private long _bodyBytes;
  private long _bodyWaitNanos;
  private boolean _bodyTooSlow;
   
  public ServerInputStream(DebugSettings debugSettings)
  { 
//  this.server=server;
    this.debugIO=debugSettings.getDebugIO();
  }

  public void setTraceStream(OutputStream traceStream)
  { _trace=traceStream;
  }

  
  public int getCount()
  { return _count;
  }

  public void resetCount()
  { _count=0;
  }

  public void start(InputStream in)
  { 
    if (in!=_raw)
    {
      // New connection: wrap its socket stream once. On later requests
      // over the same connection, keep _in so bytes already buffered
      // ahead (the start of the next request) are not lost.
      _raw=in;
      _in=new BufferedInputStream(new ReadTimer(in),8192);
    }
    _count=0;
  }

  /**
   * <p>Limit the head of the next request, from its request line to the end
   *   of its headers. Called after start(), for each request, and undone by
   *   endHead().
   * </p>
   *
   * @param maxBytes The size over which readAsciiLine() stops, and
   *   isHeadTooLarge() is true
   * @param maxMs The time from the first byte after which a read throws an
   *   InterruptedIOException. The wait for the first byte does not count.
   */
  public void startHead(int maxBytes,int maxMs)
  {
    _maxHeadBytes=maxBytes;
    _maxHeadNanos=maxMs*1000000L;
    _headStarted=false;
    _inHead=true;
    _inBody=false;
    _bodyTooSlow=false;
  }

  /**
   * <p>Lift the limits of startHead(), before the body is read.
   * </p>
   */
  public void endHead()
  { _inHead=false;
  }

  /**
   * <p>Hold the body to a rate, once the head is read. Only the time spent
   *   waiting for the client counts, and not what the reader of the body does
   *   between its reads. Undone by the next startHead().
   * </p>
   *
   * @param graceMs The time the client may take beyond what the rate gives it
   * @param bytesPerSecond The rate. The body is not limited if it is 0.
   */
  public void startBody(int graceMs,int bytesPerSecond)
  {
    _bodyGraceNanos=graceMs*1000000L;
    _bodyBytesPerSecond=bytesPerSecond;
    _bodyBytes=0;
    _bodyWaitNanos=0;
    _inBody=bytesPerSecond>0;
  }

  /**
   * <p>Whether the body has fallen behind its rate. Every read from the socket
   *   then throws an InterruptedIOException.
   * </p>
   */
  public boolean isBodyTooSlow()
  { return _bodyTooSlow;
  }

  public boolean isHeadTooLarge()
  { return _inHead && _count>_maxHeadBytes;
  }


  @Override
  public final int read()
    throws IOException
  {
    final int val=_in.read();
    if (val>-1)
    { 
      _count++;
      if (_trace!=null)
      { 
        _trace.write(val);
        _trace.flush();
      }

    }
    return val;
  }

  @Override
  public final int read(byte[] b,int start,int len)
    throws IOException
  {
    final int count=_in.read(b,start,len);
    if (count>0)
    { _count+=count;
    }
    
    if (_trace!=null)
    { 
      if (count==-1)
      { _trace.write("[EOS]".getBytes());
      }
      else if (start>-1 && start<b.length && start+count<=b.length)
      { _trace.write(b,start,count);
      }
      else 
      { 
        _trace.write
          (("Index? b.length="+b.length+", start="+start+", count="+count)
            .getBytes()
          );
      }
      _trace.flush();
    }
    return count;
  }

  @Override
  public final int readLine(final byte[] bytes,final int start,final int len)
    throws IOException
  {
    for (int i=0;i<len;i++)
    { 
      final int b=read();
      if (b==-1)
      { return -1;
      }
      bytes[start+i]=(byte) b;
      
      if (b=='\n')
      { return i+1;
      }
    }
    return len;
  }

  /**
   * Read a line of ascii text ending with an \n, which
   *   must be preceded with a \r. Returns what it has of the line when the
   *   head gets too large.
   */
  public final String readAsciiLine()
    throws IOException
  {
    String ret=null;
    while (true)
    {
      int count=readLine(_byteBuffer,0,256);
      if (count==-1)
      { break;
      }

      for (int i=0;i<count;i++)
      { _charBuffer[i]=(char) _byteBuffer[i];
      }

      if (_charBuffer[count-1]=='\n')
      { 
    	  if (debugIO)
    	  { log.fine("Found LF");
      	}
    	  
        // Deal with possibility of just a \n as a line term 
        //  from slack clients.
        final int trim=(count==1||_charBuffer[count-2]!='\r')?1:2;

        if (debugIO)
        {
          if (trim==1)
          { 
            if (count==1)
            { log.fine("Buffer only contains an LF");
            }
            else
            { log.fine("Char before LF = '"+(int) _charBuffer[count-2]+"'");
            }
          }
        }
        
        if (ret==null)
        { ret=new String(_charBuffer,0,count-trim);
        }
        else
        { ret=ret.concat(new String(_charBuffer,0,count-trim));
        }
        break;
      }
      else
      {
        final int trim=_charBuffer[count-1]=='\r'?1:0;
        
        if (debugIO)
        {
          if (trim==1)
          { log.fine("Buffer ends in CR");
          }
        }
        
        if (ret==null)
        { ret=new String(_charBuffer,0,count-trim);
        }
        else
        { ret=ret.concat(new String(_charBuffer,0,count-trim));
        }
        if (debugIO)
        { log.fine("Read partial line: "+ret);
        }
        if (isHeadTooLarge())
        { break;
        }
      }
    }
    if (debugIO)
    { log.fine("Read complete line: "+ret);
    }
    return ret;
  }

  @Override
  public final void close()
    throws IOException
  { 
    // Don't close anything here. This messes up the low level protocol
  }
  
  public final void cleanup()
  { 
    _in=null;
    _raw=null;
    
  }

  /**
   * <p>Holds the reads which a head or a body takes from the socket to the
   *   time it is given. Under the buffer, so there is one check for each read
   *   from the socket, and not for each byte.
   * </p>
   */
  private final class ReadTimer
    extends FilterInputStream
  {
    ReadTimer(InputStream in)
    { super(in);
    }

    @Override
    public int read(byte[] b,int start,int len)
      throws IOException
    {
      if (_inBody)
      { return readBody(b,start,len);
      }
      final int count=super.read(b,start,len);
      if (_inHead && count>0)
      {
        final long now=System.nanoTime();
        if (!_headStarted)
        {
          _headStarted=true;
          _headDeadline=now+_maxHeadNanos;
        }
        else if (now-_headDeadline>0)
        { throw new InterruptedIOException("Request head took too long");
        }
      }
      return count;
    }

    private int readBody(byte[] b,int start,int len)
      throws IOException
    {
      if (!_bodyTooSlow)
      {
        final long before=System.nanoTime();
        final int count=super.read(b,start,len);
        _bodyWaitNanos+=System.nanoTime()-before;
        if (count<=0)
        { return count;
        }
        _bodyBytes+=count;
        if (_bodyWaitNanos-_bodyGraceNanos
            <=_bodyBytes*1000000000d/_bodyBytesPerSecond
           )
        { return count;
        }
        _bodyTooSlow=true;
      }
      throw new InterruptedIOException("Request body is too slow");
    }
  }
}
