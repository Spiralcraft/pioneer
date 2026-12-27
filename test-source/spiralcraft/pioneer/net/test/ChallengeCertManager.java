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

import java.io.FileInputStream;
import java.io.InputStream;
import java.net.Socket;
import java.security.KeyStore;
import java.security.Principal;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;

import javax.net.ssl.KeyManager;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.X509ExtendedKeyManager;

import spiralcraft.pioneer.net.CertManager;
import spiralcraft.vfs.Resource;

/**
 * <p>A CertManager that answers an acme-tls/1 handshake with the key "other"
 *   of the test keystore, and leaves any other to the server's own key.
 * </p>
 */
class ChallengeCertManager
  implements CertManager
{
  private static final String ALIAS="other";

  @Override
  public KeyManager decorateKeyManager(KeyManager km)
  { return new ChallengeKeyManager((X509ExtendedKeyManager) km);
  }

  @Override
  public void setKeystoreInfo(Resource resource,String passphrase,String alias)
  {
  }

  @Override
  public void refreshKeystore()
  {
  }

  @Override
  public void socketReady()
  {
  }

  @Override
  public String[] getDomains()
  { return null;
  }

  @Override
  public void start()
  {
  }

  @Override
  public void stop()
  {
  }

  private static class ChallengeKeyManager
    extends X509ExtendedKeyManager
  {
    private final X509ExtendedKeyManager delegate;
    private final KeyStore keyStore;

    ChallengeKeyManager(X509ExtendedKeyManager delegate)
    {
      this.delegate=delegate;
      try (InputStream in=new FileInputStream(DomainKeyCheck.KEYSTORE))
      {
        keyStore=KeyStore.getInstance("JKS");
        keyStore.load(in,DomainKeyCheck.PASSPHRASE.toCharArray());
      }
      catch (Exception x)
      { throw new RuntimeException(x);
      }
    }

    @Override
    public String chooseServerAlias
      (String keyType,Principal[] issuers,Socket socket)
    {
      if ("acme-tls/1".equals
            (((SSLSocket) socket).getHandshakeApplicationProtocol())
          )
      { return "RSA".equals(keyType)?ALIAS:null;
      }
      return delegate.chooseServerAlias(keyType,issuers,socket);
    }

    @Override
    public X509Certificate[] getCertificateChain(String alias)
    {
      if (!alias.equals(ALIAS))
      { return delegate.getCertificateChain(alias);
      }
      try
      {
        return new X509Certificate[]
          {(X509Certificate) keyStore.getCertificate(ALIAS)};
      }
      catch (Exception x)
      { throw new RuntimeException(x);
      }
    }

    @Override
    public PrivateKey getPrivateKey(String alias)
    {
      if (!alias.equals(ALIAS))
      { return delegate.getPrivateKey(alias);
      }
      try
      {
        return (PrivateKey) keyStore.getKey
          (ALIAS,DomainKeyCheck.PASSPHRASE.toCharArray());
      }
      catch (Exception x)
      { throw new RuntimeException(x);
      }
    }

    @Override
    public String[] getServerAliases(String keyType,Principal[] issuers)
    { return delegate.getServerAliases(keyType,issuers);
    }

    @Override
    public String[] getClientAliases(String keyType,Principal[] issuers)
    { return delegate.getClientAliases(keyType,issuers);
    }

    @Override
    public String chooseClientAlias
      (String[] keyType,Principal[] issuers,Socket socket)
    { return delegate.chooseClientAlias(keyType,issuers,socket);
    }
  }
}
