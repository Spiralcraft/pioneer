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
package spiralcraft.pioneer.net.test;

import java.io.File;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;

import javax.net.ssl.SNIHostName;
import javax.net.ssl.SNIServerName;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import spiralcraft.pioneer.net.KeyContext;
import spiralcraft.pioneer.net.SecureServerSocketFactory;
import spiralcraft.vfs.Resolver;

/**
 * <p>Which key a SecureServerSocketFactory answers a TLS handshake with, for
 *   DomainKeyTest.assy.xml. The keys are those test.ant.xml makes in
 *   out/keystore.jks: "test" is the domain's, and "other" stands for a
 *   default key or for the answer to an ACME challenge.
 * </p>
 */
public class DomainKeyCheck
{
  static final String KEYSTORE="out/keystore.jks";
  static final String PASSPHRASE="changeit";

  private static final int TIMEOUT_MS=5000;

  /**
   * <p>The subject of the certificate a client gets for a server name, or
   *   "none" when the handshake fails.
   * </p>
   *
   * @param configured The domain as configured
   * @param requested The server name the client asks for
   * @param withDefault Whether there is a second key context with no domains
   */
  public static String subject
    (String configured,String requested,boolean withDefault)
    throws Exception
  {
    ArrayList<KeyContext> contexts=new ArrayList<>();
    contexts.add(keyContext("test",configured));
    if (withDefault)
    { contexts.add(keyContext("other",null));
    }
    return handshake(contexts,requested,"http/1.1");
  }

  /**
   * <p>The same for the handshake of an ACME challenge, answered by a
   *   certificate manager.
   * </p>
   */
  public static String challengeSubject(String configured,String requested)
    throws Exception
  {
    ArrayList<KeyContext> contexts=new ArrayList<>();
    KeyContext context=keyContext("test",configured);
    context.setCertManager(new ChallengeCertManager());
    contexts.add(context);
    return handshake(contexts,requested,"acme-tls/1");
  }

  private static KeyContext keyContext(String alias,String domain)
    throws Exception
  {
    KeyContext context=new KeyContext();
    context.setKeystoreResource
      (Resolver.getInstance().resolve(new File(KEYSTORE).toURI()));
    context.setPassphrase(PASSPHRASE);
    context.setKeyAlias(alias);
    if (domain!=null)
    { context.setDomains(new String[] {domain});
    }
    return context;
  }

  private static String handshake
    (ArrayList<KeyContext> contexts,String requested,String protocol)
    throws Exception
  {
    SecureServerSocketFactory factory=new SecureServerSocketFactory();
    factory.setKeyContexts(contexts.toArray(new KeyContext[contexts.size()]));
    factory.start();
    try
      (ServerSocket server
        =factory.createServerSocket(0,1,InetAddress.getLoopbackAddress())
      )
    {
      Thread acceptor=new Thread(() -> accept(factory,server),"DomainKeyCheck");
      acceptor.setDaemon(true);
      acceptor.start();
      return connect(server.getLocalPort(),requested,protocol);
    }
    finally
    { factory.stop();
    }
  }

  private static void accept
    (SecureServerSocketFactory factory,ServerSocket server)
  {
    try (Socket socket=server.accept())
    {
      socket.setSoTimeout(TIMEOUT_MS);
      factory.configureConnectedSocket(socket);
      // Until the client closes
      socket.getInputStream().read();
    }
    catch (Exception x)
    { // The client sees the failure, and reports it
    }
  }

  private static String connect(int port,String requested,String protocol)
    throws Exception
  {
    // A context for each handshake: one that is shared resumes the session of
    //   an earlier handshake, with that one's certificate
    SSLContext context=SSLContext.getInstance("TLS");
    context.init(null,new TrustManager[] {new TrustAll()},null);
    try
      (SSLSocket socket
        =(SSLSocket) context.getSocketFactory()
          .createSocket(InetAddress.getLoopbackAddress(),port)
      )
    {
      socket.setSoTimeout(TIMEOUT_MS);
      SSLParameters params=socket.getSSLParameters();
      params.setServerNames
        (Collections.<SNIServerName>singletonList(new SNIHostName(requested)));
      params.setApplicationProtocols(new String[] {protocol});
      socket.setSSLParameters(params);
      try
      { socket.startHandshake();
      }
      catch (SSLHandshakeException | SocketException x)
      {
        // Refused. On Windows the server's close can abort the connection
        //   before the alert is read, which is a SocketException
        return "none";
      }
      return ((X509Certificate) socket.getSession().getPeerCertificates()[0])
        .getSubjectX500Principal().getName();
    }
  }

  /**
   * Accepts any certificate, since the keys are made for the run
   */
  private static class TrustAll
    implements X509TrustManager
  {
    @Override
    public void checkClientTrusted(X509Certificate[] chain,String authType)
    {
    }

    @Override
    public void checkServerTrusted(X509Certificate[] chain,String authType)
    {
    }

    @Override
    public X509Certificate[] getAcceptedIssuers()
    { return new X509Certificate[0];
    }
  }
}
