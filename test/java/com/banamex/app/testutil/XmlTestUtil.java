package com.banamex.app.testutil;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/** XML helpers for the tests. */
public final class XmlTestUtil {

  private XmlTestUtil() {}

  /** Parses the XML; if it is malformed the test fails with the XML in the message. */
  public static Document parse(String xml) {
    try {
      DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
      return f.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    } catch (Exception e) {
      throw new AssertionError("XML mal formado: " + e.getMessage() + "\n" + xml, e);
    }
  }

  /** Names of the direct children of the first element with that name. */
  public static List<String> childNames(Document doc, String parentName) {
    NodeList parents = doc.getElementsByTagName(parentName);
    List<String> names = new ArrayList<>();
    if (parents.getLength() == 0) {
      return names;
    }
    NodeList children = parents.item(0).getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
      if (children.item(i).getNodeType() == Node.ELEMENT_NODE) {
        names.add(children.item(i).getNodeName());
      }
    }
    return names;
  }

  /** Text of the first element with that name (null if it does not exist). */
  public static String text(Document doc, String name) {
    NodeList l = doc.getElementsByTagName(name);
    return l.getLength() == 0 ? null : l.item(0).getTextContent();
  }

  /** Tells whether the XML has namespaces or URLs. */
  public static boolean hasUrls(String xml) {
    return xml.contains("xmlns") || xml.contains("http://") || xml.contains("https://");
  }
}
