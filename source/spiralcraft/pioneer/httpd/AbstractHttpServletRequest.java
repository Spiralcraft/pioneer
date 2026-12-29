//
// Copyright (c) 1998,2009 Michael Toth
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

import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.Iterator;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Enumeration;

import java.io.IOException;

import java.nio.charset.Charset;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;

import javax.servlet.http.HttpServletRequest;

import javax.servlet.RequestDispatcher;

import spiralcraft.log.Level;
import spiralcraft.log.ClassLog;
import spiralcraft.net.http.FormTooLargeException;
import spiralcraft.net.mime.ContentTypeHeader;

import spiralcraft.servlet.kit.FormLimit;
import spiralcraft.servlet.kit.RequestPath;
import spiralcraft.time.Clock;


import spiralcraft.pioneer.servlet.VariableManager;
import spiralcraft.servlet.kit.DispatcherType;

import spiralcraft.util.IteratorEnumeration;


/** 
 * Abstract HttpServletRequest implementation for top level or dispatched
 *   requests
 */
public abstract class AbstractHttpServletRequest
  implements HttpServletRequest
{
  private static final ClassLog log
    =ClassLog.getInstance(AbstractHttpServletRequest.class);
  
  protected static final VariableManager NULL_FORM=new VariableManager();
  private static final Charset UTF_8=Charset.forName("UTF-8");
  
  protected final DateFormat _rfc1123HeaderDateFormat
    =new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'");
  { _rfc1123HeaderDateFormat.setTimeZone(TimeZone.getTimeZone("GMT"));
  }

  protected final DateFormat[] _altDateFormats
    ={ new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'UTC'")
     , new SimpleDateFormat("EEEE, dd-MMM-yy HH:mm:ss 'GMT'")
     , new SimpleDateFormat("EEE MMM d HH:mm:ss yyyy")
     };
  {
    _altDateFormats[0].setTimeZone(TimeZone.getTimeZone("GMT"));
    _altDateFormats[1].setTimeZone(TimeZone.getTimeZone("GMT"));
    _altDateFormats[2].setTimeZone(TimeZone.getTimeZone("GMT"));
  }

	protected class Variable
	{
		public String name;
		public String value;

    @Override
    public String toString()
    { return name+"="+value;
    }
	}

	protected HttpServiceContext _context;
	protected String _pathInfo;
	protected String _pathTranslated;
	protected String _queryString;
	protected String _requestURI;
  private String _requestPath;
  private String _matchPath;
  private boolean _malformed;
  protected VariableManager _query;
  protected VariableManager _post;
  private FormTooLargeException _postFailure;
	protected String _servletPath;
	protected String _contextPath;
  protected final HashMap<String,Object> _attributes
    =new HashMap<String,Object>();
  protected long _startTime;	
  protected DebugSettings debugSettings;
  protected String _characterEncoding;
  protected ContentTypeHeader _contentType;
  protected DispatcherType _source;

  protected ClassLog _log
    =ClassLog.getInstance(AbstractHttpServletRequest.class);

  /**
   * 
   * @return Whether this is the original request or a wrapper created for dispatch
   */
  public abstract boolean isDispatch();
  
  public DebugSettings getDebugSettings()
  { return debugSettings;
  }
  
  public void setDebugSettings(DebugSettings ds)
  { debugSettings=ds;
  }  
  /**
   * Initialize before use
   */
  public void start()
  { 
    _context=null;
    _pathInfo=null;
    _pathTranslated=null;
    _queryString=null;
    _requestURI=null;
    resolvePath();
    _query=null;
    _post=null;
    _postFailure=null;
    _servletPath="";
    _contextPath="";
    _contentType=null;
    _characterEncoding=null;
	  _attributes.clear();
    _startTime=Clock.instance().approxTimeMillis();

  }

  public DispatcherType getSource()
  { return _source;
  }
  
  public void cleanup()
  { _attributes.clear();
  }
  
  public abstract byte[] getRawRemoteAddress();
  
  public void setServiceContext(HttpServiceContext context)
  { 
    _context=context;
    if (_context!=null)
    { contextResolved();
    }
  }

  protected void contextResolved()
  {
  }

  /**
   * <p>A path without a leading "/" is taken from the path of this request:
   *   "header.html" is "/reports/2026/header.html" in the context when the
   *   request is for "/reports/2026/summary".
   * </p>
   */
  @Override
  public RequestDispatcher getRequestDispatcher(String uri)
  { 
    if (!uri.startsWith("/"))
    {
      String path=getServletPath();
      if (getPathInfo()!=null)
      { path+=getPathInfo();
      }
      uri
        =path.isEmpty()
        ?"/"+uri
        :RequestPath.encode(path.substring(0,path.lastIndexOf('/')+1))+uri;
    }
    return _context.getRequestDispatcher(uri);
  }

  @Override
  public String getContextPath()
  { 
    if (debugSettings.getDebugAPI())
    { log.fine(_contextPath);
    }
    return _contextPath;
  }

	@Override
  public String getPathTranslated()
	{
		if (_pathTranslated==null)
		{ _pathTranslated=_context.getRealPath(_pathInfo);
		}
    if (debugSettings.getDebugService())
    { log.fine(_pathTranslated);
    }
		return _pathTranslated;
	}
  
	@Override
  public String getPathInfo()
	{ 
	  
    if (debugSettings.getDebugAPI())
    { log.fine(_pathInfo);
    }
	  return _pathInfo;
	}
	
	
	@Override
  public String getQueryString()
	{ return _queryString;
	}

  /**
   * The start time of the request
   */
  public long getStartTime()
  { return _startTime;
  }

  /**
   *@deprecated
   */
  @Override
  @Deprecated
  public String getRealPath(String alias)
	{ return _context.getRealPath(alias);
	}
  
	/**
	 * <p>The Servlet path relative to this context, starting with a "/", or
	 *   "" if the Servlet is the default servlet for the root context (ie.
	 *   mapped to "/**")
	 * </p>
	 */
	@Override
  public String getServletPath()
	{ 
    if (debugSettings.getDebugAPI())
    { log.fine(_servletPath);
    }
	  
	  return _servletPath;
	} 

	@Override
  public String getRequestURI()
	{ 
	  
    if (debugSettings.getDebugAPI())
    { log.fine(_requestURI);
    }
	  return _requestURI;
	}
  
  /**
   * Reset the URI 
   */
  public void updateURI(String uri)
  { 
    _requestURI=uri;
    resolvePath();
    _pathTranslated=null;
    _pathInfo=null;
    calcPathInfo();
  }

  /**
   * Called by the server to specify the part of
   *   the URI that refers to the servlet being
   *   invoked.
   *
   * Once this information is supplied, derived
   *   properties such as pathTranslated() and
   *   pathInfo() can be determined.
   */
  public void updateServletPath(String servletPath)
  { 
    _servletPath=(servletPath==null?"":servletPath);
    calcPathInfo();
  }

  /**
   * <p>The portion of the request URI that indicates the context of the
   * request. The context path always comes first in a request URI. 
   * </p>
   * 
   * <p>The path starts with a "/" character but does not end with a "/" 
   * character.  For servlets in the default (root) context, this method 
   * returns "".
   * </p>
   * 
   */
  
  public void updateContextPath(String contextPath)
  { 
    _contextPath=contextPath;
    calcPathInfo();
  
  }
  
  @Override
  public int getIntHeader(String name)
  {
    String var=getHeader(name);
    if (var==null)
    { return -1;
    }
    try
    { return Integer.parseInt(var); 
    }
    catch (NumberFormatException x)
    { return -2;
    }
  }
  
  @Override
  public long getDateHeader(String name)
    throws IllegalArgumentException
  {
    String value=getHeader(name);
    if (value==null)
    { return 0;
    }
    else
    { 
      try
      { return _rfc1123HeaderDateFormat.parse(value).getTime();
      }
      catch (ParseException x)
      { }

      for (int i=0;i<_altDateFormats.length;i++)
      {
        try
        { return _altDateFormats[i].parse(value).getTime();
        }
        catch (ParseException x)
        { }
      }
      throw new IllegalArgumentException("Unrecognized date format '"+value+"'");
    }
  }

  
	@Override
  public String getParameter(String name)
	{ 
    ensureParameters();
    String ret=_query.getValue(name);
    if (ret!=null)
    { return ret;
    } 
    return _post.getValue(name);
	}
	
	@Override
  public Map<String,String[]> getParameterMap()
  {
    Map<String,String[]> map=new HashMap<String,String[]>();
    for (String name : getParameterNameList())
    { map.put(name, getParameterValues(name));
    }
    return map;
  }
  
  protected List<String> getParameterNameList()
  {
    ensureParameters();
    ArrayList<String> names=new ArrayList<String>();
    Iterator<String> it=_query.getNames();
    while (it.hasNext())
    { names.add(it.next());
    }
    it=_post.getNames();
    while (it.hasNext())
    { names.add(it.next());
    }
    return names;
    
  }
  
	@Override
  public Enumeration<String> getParameterNames()
	{ return new IteratorEnumeration<String>(getParameterNameList().iterator());
	}
	
	@Override
  public String[] getParameterValues(String name)
	{
    ensureParameters();
    String[] queryRet=_query.getList(name);
    String[] postRet=_post.getList(name);
    
    if (queryRet!=null && queryRet.length>0
        && (postRet==null || postRet.length==0)
       )
    { return queryRet;
    }
       
    if (postRet!=null && postRet.length>0
        && (queryRet==null || queryRet.length==0)
       )
    { return postRet;
    }
    
    if (queryRet!=null && postRet!=null)
    {
      String[] ret=new String[queryRet.length+postRet.length];
      System.arraycopy(queryRet,0,ret,0,queryRet.length);
      System.arraycopy(postRet,0,ret,queryRet.length,postRet.length);
      return ret;
    }

    return null;
	}

	@Override
  public Object getAttribute(String name)
	{ 
	  Object ret=_attributes.get(name);
	  if (debugSettings.getDebugService())
	  { log.fine(name +" = "+ ret);
	  }
	  return ret;
	}

  @Override
  public Enumeration<String> getAttributeNames()
  { return new IteratorEnumeration<String>(_attributes.keySet().iterator());
  }

  @Override
  public void setAttribute(String name,Object value)
  { 
    if (debugSettings.getDebugService())
    { log.fine(name +" = "+ value);
    }
    
    Object oldval=_attributes.remove(name);
    if (oldval!=null)
    { 
      _attributes.put(name,value);
      if (_context!=null)
      { _context.fireRequestAttributeReplaced(this,name,oldval);
      }
    }
    else
    {
      _attributes.put(name,value);
      if (_context!=null)
      { _context.fireRequestAttributeAdded(this,name,value);
      }
    }
  }

  @Override
  public void removeAttribute(String name)
  { 
    Object oldval=_attributes.remove(name);
    if (oldval!=null && _context!=null)
    { _context.fireRequestAttributeRemoved(this,name,oldval);
    }
  }
  
	@Override
  public int getContentLength()
	{ 
	  return getIntHeader("Content-Length");
	}
	
	@Override
  public String getContentType()
	{ 
    if (_contentType==null)
    { 
      String header=getHeader("Content-Type");
      try
      {
        if (header!=null)
        { parseContentType(header);
        }
        else
        { 
          //log.fine("No content type header");
          return null;
        }
      }
      catch (IOException x)
      { log.log(Level.WARNING,"Error parsing Content-Type: "+header,x);
      }

    }
    
    String ret=_contentType!=null?_contentType.getRawValue():null;
    // log.fine("getContentType() returning "+ret);
    return ret;
	}
	
  @Override
  public String getCharacterEncoding()
  { 
    if (_characterEncoding==null)
    { 
      String header=getHeader("Content-Type");
      try
      {
        if (header!=null)
        { parseContentType(header);
        }
      }
      catch (IOException x)
      { log.log(Level.WARNING,"Error parsing Content-Type: "+header,x);
      }

    }
    return _characterEncoding;
  }
  
  private void parseContentType(String header)
    throws IOException
  {
    ContentTypeHeader parsed=new ContentTypeHeader("Content-Type",header);
    String encoding=parsed.getParameter("charset");
    if (encoding!=null)
    { _characterEncoding=encoding;
    }
    _contentType=parsed;
    // log.fine("Content-Type full type: "+_contentType.getFullType());
  }
  
  /**
   * The address without the query, as specified; for the whole address see
   *   RequestPath.fullRequestURL()
   */
  @Override
  public StringBuffer getRequestURL()
  {
    StringBuffer buf=new StringBuffer();
    buf.append(getScheme()).append("://");
    buf.append(getServerName());
    if (   (!isSecure() && getServerPort()!=80)
        || (isSecure() && getServerPort()!=443)
       )
    { buf.append(":").append(getServerPort());
    }
    buf.append(getRequestURI());
    return buf;
  }  
  
  /**
   * Return the port to redirect to for an https connection
   * 
   * @return
   */
  public int getSecurePort()
  { 
    return 
      isSecure()
      ?getServerPort()
      :_context.getSecurePort()!=null
      ?_context.getSecurePort()
      :this.getServerPort()-80+443;
  }
  
  /**
   * Return the port to redirect to for an http connection
   * 
   * @return
   */
  public int getStandardPort()
  { 
    return 
      !isSecure()
      ?getServerPort()
      :_context.getStandardPort()!=null
      ?_context.getStandardPort()
      :this.getServerPort()-443+80;
  }  
  
  
	protected void calcPathInfo()
	{ 
	  // From servlet 2.5 getPathInfo() docs:
	  //
	  // The extra path information follows the servlet path but precedes the
	  //   query string and will start with a "/" character.
	  // This method returns null if there was no extra path information. 
	  
	  // An empty segment within the context or servlet path, as in
	  //   "//context/x", is not a part of the path info.

	  String prefix=_contextPath+_servletPath;
	  String path=_requestPath.startsWith(prefix)?_requestPath:_matchPath;
	  _pathInfo
	    =path.startsWith(prefix) && path.length()>prefix.length()
	    ?path.substring(prefix.length())
	    :null;
	}

  /**
   * Computes the forms of the path of the URI, to be called whenever it is
   *   set. A dispatched request can have its query in its URI, where it stays.
   */
  protected void resolvePath()
  {
    _requestPath=null;
    _matchPath=null;
    _malformed=false;
    if (_requestURI!=null)
    {
      int pos=_requestURI.indexOf('?');
      String raw=pos<0?_requestURI:_requestURI.substring(0,pos);
      String query=pos<0?"":_requestURI.substring(pos);
      String path=RequestPath.decode(raw);
      if (path==null)
      {
        _malformed=true;
        path=raw;
      }
      _requestPath=path+query;
      _matchPath=RequestPath.match(path)+query;
    }
  }

  /**
   * Whether the URI has a "%" that does not begin an escape. The path is then
   *   the URI as it is.
   */
  boolean isMalformed()
  { return _malformed;
  }

  /**
   * The path of the request within a context, decoded and in the form to
   *   match (see RequestPath): what filters and constraints judge, and what
   *   servlets and files are found by.
   *
   * @param contextPath The path of the context of this request, or of one
   *   above it
   */
  public String getMatchPath(String contextPath)
  { return _matchPath.substring(contextPath.length());
  }

  protected synchronized void ensureParameters()
  {
    ensureQuery();
    ensurePost();
  }

  protected synchronized void ensureQuery()
  {
    if (_query==null)
    { _query=VariableManager.fromQuery(this);
    }
  }

  private synchronized void ensurePost()
  {
    
    if (_postFailure!=null)
    { 
      // The body has been read, so it can not be tried again
      throw new IllegalStateException(_postFailure.getMessage(),_postFailure);
    }

    if (_post==null)
    {
      if (getContentType()!=null
          && _contentType.getFullType()
            .equalsIgnoreCase("application/x-www-form-urlencoded")
          && getContentLength()>0            
         )
      { 
        try
        {
          _post=VariableManager.fromStream
                (getContentLength()
                ,getInputStream()
                ,_characterEncoding!=null?Charset.forName(_characterEncoding):UTF_8
                ,FormLimit.fieldsOf(this)
                );
          if (getDebugSettings().getDebugService())
          { _log.log(Level.DEBUG,"Read post: ["+_post.toString()+"]");
          }
        }
        catch (FormTooLargeException x)
        {
          _postFailure=x;
          throw new IllegalStateException(x.getMessage(),x);
        }
        catch (IOException x)
        { 
          _log.log
            (Level.INFO,"IOException reading post of length "
              +getContentLength()+": "+x.toString()
            );
          _post=NULL_FORM;
        }
      }
      else
      { 
        // XXX Deal with multipart
        _post=NULL_FORM;
      }
    }
  }

  
}

