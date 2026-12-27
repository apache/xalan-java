/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xalan.processor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.res.XSLTErrorResources;
import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemTemplateElement;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.xslt.util.StringUtil;
import org.apache.xml.utils.IntStack;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.AttributesImpl;

/**
 * This class acts as the superclass for all XSLT stylesheet element
 * processors, and deals with things that are common to all 
 * stylesheet elements.
 * 
 * @see <a href="https://www.w3.org/TR/xslt-30/#xsd11-schema-for-xslt">XML Schema 1.1 definition for XSLT 3.0 stylesheets</a>
 */
public class XSLTElementProcessor extends ElemTemplateElement
{
  static final long serialVersionUID = 5597421564955304421L;

  /**
   * Construct a processor for top-level elements.
   * @see <a href="http://www.w3.org/TR/xslt#dtd">XSLT DTD</a>
   */
  XSLTElementProcessor(){}
	
  private IntStack m_savedLastOrder;

  /**
   * The element definition that this processor conforms to.
   */
  private XSLTElementDef m_elemDef;

  /**
   * Get the element definition that belongs to this element.
   *
   * @return The element definition object that produced and constrains this element.
   */
  XSLTElementDef getElemDef()
  {
    return m_elemDef;
  }

  /**
   * Set the element definition that belongs to this element.
   *
   * @param def The element definition object that produced and constrains this element.
   */
  void setElemDef(XSLTElementDef def)
  {
    m_elemDef = def;
  }
  
  protected XSLAttributeImpl m_xsl_attribute_impl = null;

  /**
   * Resolve an external entity.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param publicId The public identifer, or null if none is
   *                 available.
   * @param systemId The system identifier provided in the XML
   *                 document.
   * @return The new input source, or null to require the
   *         default behaviour.
   */
  public InputSource resolveEntity(
          StylesheetHandler handler, String publicId, String systemId)
            throws org.xml.sax.SAXException
  {
    return null;
  }

  /**
   * Receive notification of a notation declaration.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param name The notation name.
   * @param publicId The notation public identifier, or null if not
   *                 available.
   * @param systemId The notation system identifier.
   * @see org.xml.sax.DTDHandler#notationDecl
   */
  public void notationDecl(StylesheetHandler handler, String name,
                           String publicId, String systemId)
  {

    // no op
  }

  /**
   * Receive notification of an unparsed entity declaration.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param name The entity name.
   * @param publicId The entity public identifier, or null if not
   *                 available.
   * @param systemId The entity system identifier.
   * @param notationName The name of the associated notation.
   * @see org.xml.sax.DTDHandler#unparsedEntityDecl
   */
  public void unparsedEntityDecl(StylesheetHandler handler, String name,
                                 String publicId, String systemId,
                                 String notationName)
  {

    // no op
  }

  /**
   * Receive notification of the start of the non-text event.  This
   * is sent to the current processor when any non-text event occurs.
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   */
  public void startNonText(StylesheetHandler handler) throws org.xml.sax.SAXException
  {

    // no op
  }

  /**
   * Receive notification of the start of an element.
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param uri The Namespace URI, or an empty string.
   * @param localName The local name (without prefix), or empty string if not namespace processing.
   * @param rawName The qualified name (with prefix).
   * @param attributes The specified or defaulted attributes.
   */
  public void startElement(
          StylesheetHandler handler, String uri, String localName, String rawName, Attributes attributes)
            throws org.xml.sax.SAXException
  {

    if (m_savedLastOrder == null)
				m_savedLastOrder = new IntStack();
			m_savedLastOrder.push(getElemDef().getLastOrder());
			getElemDef().setLastOrder(-1);
  }

  /**
   * Receive notification of the end of an element.
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param uri The Namespace URI, or an empty string.
   * @param localName The local name (without prefix), or empty string if not namespace processing.
   * @param rawName The qualified name (with prefix).
   */
  public void endElement(
          StylesheetHandler handler, String uri, String localName, String rawName)
            throws org.xml.sax.SAXException
  {
		if (m_savedLastOrder != null && !m_savedLastOrder.empty())
			getElemDef().setLastOrder(m_savedLastOrder.pop());
		
		if (!getElemDef().getRequiredFound())
			handler.error(XSLTErrorResources.ER_REQUIRED_ELEM_NOT_FOUND, new Object[]{getElemDef().getRequiredElem()}, null);
  }

  /**
   * Receive notification of character data inside an element.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param ch The characters.
   * @param start The start position in the character array.
   * @param length The number of characters to use from the
   *               character array.
   */
  public void characters(
          StylesheetHandler handler, char ch[], int start, int length)
            throws org.xml.sax.SAXException
  {
    handler.error(XSLTErrorResources.ER_CHARS_NOT_ALLOWED, null, null);//"Characters are not allowed at this point in the document!",
                  //null);
  }

  /**
   * Receive notification of ignorable whitespace in element content.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param ch The whitespace characters.
   * @param start The start position in the character array.
   * @param length The number of characters to use from the
   *               character array.
   */
  public void ignorableWhitespace(
          StylesheetHandler handler, char ch[], int start, int length)
            throws org.xml.sax.SAXException
  {

    // no op
  }

  /**
   * Receive notification of a processing instruction.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param target The processing instruction target.
   * @param data The processing instruction data, or null if
   *             none is supplied.
   */
  public void processingInstruction(
          StylesheetHandler handler, String target, String data)
            throws org.xml.sax.SAXException
  {

    // no op
  }

  /**
   * Receive notification of a skipped entity.
   *
   *
   * @param handler non-null reference to current StylesheetHandler that is constructing the Templates.
   * @param name The name of the skipped entity.
   */
  public void skippedEntity(StylesheetHandler handler, String name)
          throws org.xml.sax.SAXException
  {

    // no op
  }

  /**
   * Set the properties of an object from the given attribute list.
   * @param handler The stylesheet's Content handler, needed for
   *                error reporting.
   * @param rawName The raw name of the owner element, needed for
   *                error reporting.
   * @param attributes The list of attributes.
   * @param target The target element where the properties will be set.
   */
  void setPropertiesFromAttributes(
          StylesheetHandler handler, String rawName, Attributes attributes, 
          ElemTemplateElement target)
            throws org.xml.sax.SAXException
  {
    setPropertiesFromAttributes(handler, rawName, attributes, target, true);
  }

  /**
   * Set the properties of an object from the given attribute list.
   * @param handler The stylesheet's Content handler, needed for
   *                error reporting.
   * @param rawName The raw name of the owner element, needed for
   *                error reporting.
   * @param attributes The list of attributes.
   * @param target The target element where the properties will be set.
   * @param throwError True if it should throw an error if an
   * attribute is not defined.
   * @return the attributes not allowed on this element.
   *
   * @throws TransformerException
   */
  Attributes setPropertiesFromAttributes(
          StylesheetHandler handler, String rawName, Attributes attributes, 
          ElemTemplateElement target, boolean throwError)
            throws org.xml.sax.SAXException
  {

    XSLTElementDef def = getElemDef();
    AttributesImpl undefines = null;
    boolean isCompatibleMode = ((null != handler.getStylesheet() 
                                 && handler.getStylesheet().getCompatibleMode())
                                || !throwError);
    if (isCompatibleMode)
      undefines = new AttributesImpl();


    // Keep track of which XSLTAttributeDefs have been processed, so 
    // I can see which default values need to be set.
    List processedDefs = new ArrayList();

    // Keep track of XSLTAttributeDefs that were invalid
    List errorDefs = new ArrayList();    
    int nAttrs = attributes.getLength();
    
    /**
     * Make XSL stylesheet attribute 'xpath-default-namespace' as the first
     * attribute, to the emitted XSL stylesheet complied tree for the
     * current stylesheet element. This ensures that, any other attribute
     * on the current element, for example XSL 'select' attributes have
     * xpath-default-namespace information available to them.
     */
    for (int i = 0; i < nAttrs; i++) 
    {
    	String xpathDefNamespaceattrUri = attributes.getURI(i);
		String xpathDefNamespaceattrLocalName = attributes.getLocalName(i);
		String xpathDefNamespaceattrQName = attributes.getQName(i);
		String xpathDefNamespaceattrValue = attributes.getValue(i);
		
    	if ((Constants.ATTRNAME_XPATH_DEFAULT_NAMESPACE).equals(xpathDefNamespaceattrLocalName)) {    		
    		XSLTAttributeDef xpathDefNamespaceAttrDef = def.getAttributeDef(xpathDefNamespaceattrUri, xpathDefNamespaceattrLocalName);

    		boolean success = xpathDefNamespaceAttrDef.setAttrValue(handler, xpathDefNamespaceattrUri, xpathDefNamespaceattrLocalName,
    				                                                xpathDefNamespaceattrQName, xpathDefNamespaceattrValue, target);
    		if (success)
    			processedDefs.add(xpathDefNamespaceAttrDef);
    		else
    			errorDefs.add(xpathDefNamespaceAttrDef);

    		break;
    	}	
    }
    
    boolean isXsInputTypeAnnotationsAttr = false;
    
    for (int i = 0; i < nAttrs; i++)
    {    	
    	if (!((Constants.ATTRNAME_XPATH_DEFAULT_NAMESPACE).equals(attributes.getLocalName(i)))) {
    		String attrUri = attributes.getURI(i);
    		// Hack for Crimson.  -sb
    		if ((null != attrUri) && (attrUri.length() == 0)
    				&& (attributes.getQName(i).startsWith("xmlns:") || 
    						attributes.getQName(i).equals("xmlns")))
    		{
    			attrUri = org.apache.xalan.templates.Constants.S_XMLNAMESPACEURI;
    		}
    		
    		String attrLocalName = attributes.getLocalName(i);
    		
    		if ((Constants.ATTRNAME_INPUT_TYPE_ANNOTATIONS).equals(attrLocalName) && (target instanceof StylesheetRoot)) {
    			// Validation of allowable values for xsl:stylesheet, xsl:transform instruction's 
    			// attribute 'input-type-annotations'. 
    			isXsInputTypeAnnotationsAttr = true;
    			String attrValue = attributes.getValue(i);
    			if (!((Constants.XS_VALIDATION_PRESERVE_STRING).equals(attrValue) || (Constants.XS_VALIDATION_STRIP_STRING).equals(attrValue) 
    					                                                          || (Constants.XS_VALIDATION_UNSPECIFIED_STRING).equals(attrValue))) {
    			   handler.error(XSLTErrorResources.ER_BAD_VALUE, new Object[]{ attrLocalName, attrValue }, null);
    			}
    		}
    		
    		XSLTAttributeDef attrDef = def.getAttributeDef(attrUri, attrLocalName);

    		if (null == attrDef)
    		{
    			if (!isCompatibleMode)
    			{
    				// This element does not allow this attribute
    				handler.error(XSLTErrorResources.ER_ATTR_NOT_ALLOWED, new Object[]{attributes.getQName(i), rawName}, null);                        
    			}
    			else
    			{
    				undefines.addAttribute(attrUri, attrLocalName,
									    						attributes.getQName(i),
									    						attributes.getType(i),
									    						attributes.getValue(i));
    			}
    		}
    		else
    		{
    			//handle secure processing
    			if (handler.getStylesheetProcessor()==null)
    				System.out.println("stylesheet processor null");
    			if (attrDef.getName().compareTo("*")==0 && handler.getStylesheetProcessor().isSecureProcessing())
    			{            
    				handler.error(XSLTErrorResources.ER_ATTR_NOT_ALLOWED, new Object[]{attributes.getQName(i), rawName}, null);            
    			}
    			else
    			{
    				String attrName = attributes.getQName(i);
    				String attrValue = attributes.getValue(i);
    				
    				if (m_xsl_attribute_impl != null) {
    					String attrLocalName1 = m_xsl_attribute_impl.getAttrLocalName();
    					String attrValue1 = m_xsl_attribute_impl.getAttrValue();

    					if (attrLocalName.equals(attrLocalName1)) {
    						attrValue = attrValue1; 
    					}
    				}
    				
    				Pattern pattern1 = Pattern.compile("(\\*|\\w+)\\:\\(\\:\\w+\\:\\)(\\*|\\w+)");
    				Matcher matcher1 = pattern1.matcher(attrValue);

    				if (matcher1.matches()) {
    					handler.error(XSLTErrorResources.ER_XPATH_COMMENT_SYNTAX1, new Object[]{ attrValue }, null);
    				}

    				pattern1 = Pattern.compile("(\\*|\\w+)\\(\\:\\w+\\:\\)\\:(\\*|\\w+)");
    				matcher1 = pattern1.matcher(attrValue);

    				if (matcher1.matches()) {
    					handler.error(XSLTErrorResources.ER_XPATH_COMMENT_SYNTAX2, new Object[]{ attrValue }, null);
    				}

    				pattern1 = Pattern.compile("(\\*|\\w+)\\s+\\:(\\*|\\w+)");
    				matcher1 = pattern1.matcher(attrValue);

    				if (matcher1.matches()) {
    					handler.error(XSLTErrorResources.ER_XPATH_NAME_STR1, new Object[]{ attrValue }, null);
    				}

    				pattern1 = Pattern.compile("(\\*|\\w+)\\:\\s+(\\*|\\w+)");
    				matcher1 = pattern1.matcher(attrValue);

    				if (matcher1.matches()) {
    					handler.error(XSLTErrorResources.ER_XPATH_NAME_STR2, new Object[]{ attrValue }, null);
    				}
    				
    				pattern1 = Pattern.compile("(\\*|\\w+)\\:");
    		    	matcher1 = pattern1.matcher(attrValue);
    		    	
    		    	if (matcher1.matches()) {
    					handler.error(XSLTErrorResources.ER_XPATH_NAME_STR3, new Object[]{ attrValue }, null);
    				}

    				// Remove any available XPath comments, from an XML 
    				// attribute value.
    				if (StringUtil.isStrHasXPathBalancedCommentDelim(attrValue)) {      					    					
    					attrValue = StringUtil.removeXPathComments(attrValue);
    				}
    				    				    				    			
    				// Remove AVT references having XPath empty expressions, from 
    				// XML attribute value.
    				if (attrDef.getSupportsAVT()) {    					
    					attrValue = attrValue.replaceAll("\\{\\s*\\}", "");    				   
    				}

    				boolean success = true;
    				if ((attrDef.getType() == XSLTAttributeDef.T_URL) && "".equals(attrValue)) {
    					success = false;  
    				}

    				if (success) {
    					success = attrDef.setAttrValue(handler, attrUri, attrLocalName, attrName, attrValue, target);
    				}    				

    				// Now we only add the element if it passed a validation check
    				if (success)
    					processedDefs.add(attrDef);
    				else
    					errorDefs.add(attrDef);
    			}
    		}    		    		
    	}    	    		
    }
    
    if ((target instanceof StylesheetRoot) && !isXsInputTypeAnnotationsAttr) {
    	// Setting xsl:stylesheet, xsl:transform attribute input-type-annotations's default
    	// value to "unspecified". 
    	XSLTAttributeDef attrDef = def.getAttributeDef(null, Constants.ATTRNAME_INPUT_TYPE_ANNOTATIONS);
    	attrDef.setAttrValue(handler, null, Constants.ATTRNAME_INPUT_TYPE_ANNOTATIONS, Constants.ATTRNAME_INPUT_TYPE_ANNOTATIONS, 
    			                                                                                                       Constants.XS_VALIDATION_UNSPECIFIED_STRING, target);
    	
    	processedDefs.add(attrDef);
    }

    XSLTAttributeDef[] attrDefs = def.getAttributes();
    int nAttrDefs = attrDefs.length;

    for (int i = 0; i < nAttrDefs; i++)
    {
      XSLTAttributeDef attrDef = attrDefs[i];
      String defVal = attrDef.getDefault();

      if (null != defVal)
      {
        if (!processedDefs.contains(attrDef))
        {
          attrDef.setDefAttrValue(handler, target);
        }
      }

      if (attrDef.getRequired())
      {
        if ((!processedDefs.contains(attrDef)) && (!errorDefs.contains(attrDef)))
          handler.error(
            XSLMessages.createMessage(
              XSLTErrorResources.ER_REQUIRES_ATTRIB, new Object[]{ rawName,
                                                                   attrDef.getName() }), null);
      }
    }

    return undefines;
  }
}
