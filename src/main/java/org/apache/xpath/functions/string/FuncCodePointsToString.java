/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xpath.functions.string;

import java.math.BigInteger;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.transformer.TransformerImpl;
import org.apache.xalan.xslt.util.XslTransformData;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xerces.util.XML11Char;
import org.apache.xerces.util.XMLChar;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xpath.XPathContext;
import org.apache.xpath.functions.FunctionOneArg;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XString;

import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSNumericType;

/**
 * Implementation of an XPath 3.1 function fn:codepoints-to-string.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncCodePointsToString extends FunctionOneArg {

    private static final long serialVersionUID = -4531182517520672452L;
    
    /**
	 * Class constructor.
	 */
	public FuncCodePointsToString() {
	    m_arity = new Short[] { 1 };
	    m_arg_seq_type_str = "xs:integer*";
		m_return_seq_type_str = "xs:string";
	}

	/**
	 * Evaluate the function. The function must return a valid object.
	 * 
	 * @param xctxt 					    An XPath context object
	 * @return 								A valid XObject
	 *
	 * @throws javax.xml.transform.TransformerException
	 */
    public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException
    {
        XObject result = null;
        
        XObject xObj = getFunctionArgEffectiveValue(m_arg0, xctxt);
        
        String resultStr = getStringFromCodePoints(xObj, xctxt);
        
        result = new XString(resultStr);
        
        return result;
    }
    
    /**
     * Method definition, to get string value from an xdm integer 
     * sequence representing code point values. 
     * 
     * @param xObj                            The supplied xdm object representing
     *                                        sequence of code points.
     * @param xctxt                           An XPath context object
     * @return                                The string value
     * @throws javax.xml.transform.TransformerException
     */
    private String getStringFromCodePoints(XObject xObj, XPathContext xctxt) 
    		                                                              throws javax.xml.transform.TransformerException {
       
       String result = null;              
       
       SourceLocator srcLocator = xctxt.getSAXLocator();
       
       StringBuffer strBuff = new StringBuffer();
       
       boolean isXmL11Support = xctxt.isXML11Support();
       
       if (!isXmL11Support && (XslTransformData.m_stylesheetRoot != null)) {
 		  StylesheetRoot stylesheetRoot = XslTransformData.m_stylesheetRoot; 
 		  
 		  TransformerImpl transformerImpl = stylesheetRoot.getTransformerImpl();
 		  
 		  isXmL11Support = transformerImpl.getXML11();
       }
       
       ResultSequence rSeq = null;
       
       if (xObj instanceof ResultSequence) {
           rSeq = (ResultSequence)xObj;
           
           int size1 = rSeq.size();
           
           for (int idx = 0; idx < size1; idx++) {
              XObject xobj0 = rSeq.item(idx);
              
              if (xobj0 instanceof XNumber) {
                 XNumber xNum = (XNumber)xobj0;
                 
                 XObject xObj2 = XslTransformEvaluationHelper.getXNumberNormalizedValue(xNum);
                 
                 if (xObj2 instanceof XNumber) {
                	 double dbl = ((XNumber)xObj2).num();

                	 if (dbl == (int)dbl) {
                		 boolean isXmlValidCodePoint = false;
                		 
                		 if (isXmL11Support) {
                			 if (isXML11ValidCodepoint((int)dbl)) {
                				 isXmlValidCodePoint = true; 
                			 }
                		 }
                		 else {
                			 if (isXML10ValidCodepoint((int)dbl)) {
                				 isXmlValidCodePoint = true; 
                			 }
                		 }                		 
                		 
                		 if (isXmlValidCodePoint) {
                   		     char[] charArr = Character.toChars((int)dbl);
                   		     strBuff.append(String.valueOf(charArr));  
                   	     }
                   	     else {        		   
                   		     throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
           																							        				     + "as an argument, an invalid XML character "
           																							        				     + "codepoint " + (int)dbl + ".", srcLocator);
                   	     }
                	 }
                	 else {
                		 throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);    
                	 }
                 }
                 else if (xObj2 instanceof XSInteger) {
                	 XSInteger xsInteger = (XSInteger)xObj2;
                	 BigInteger bigInt = xsInteger.intValue();
                	 
                	 boolean isXmlValidCodePoint = false;
                	 
                	 if (isXmL11Support) {
            			 if (isXML11ValidCodepoint(bigInt.intValue())) {
            				 isXmlValidCodePoint = true; 
            			 }
            		 }
            		 else {
            			 if (isXML10ValidCodepoint(bigInt.intValue())) {
            				 isXmlValidCodePoint = true; 
            			 }
            		 } 

                	 if (isXmlValidCodePoint) {
               		     char[] charArr = Character.toChars(bigInt.intValue());
               		     strBuff.append(String.valueOf(charArr));  
               	     }
               	     else {        		   
               		     throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
       																							        				     + "as an argument, an invalid XML character "
       																							        				     + "codepoint " + bigInt.intValue() + ".", srcLocator);
               	     }
                 }
                 else {
                	 throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator); 
                 }
              }
              else if (xobj0 instanceof XSNumericType) {
                 String str1 = ((XSNumericType)xobj0).stringValue();
                 
                 double dbl = (Double.valueOf(str1)).doubleValue();                 
                 
                 if (dbl == (int)dbl) {
                	 boolean isXmlValidCodePoint = false;
                	 
                	 if (isXmL11Support) {
                		 if (isXML11ValidCodepoint((int)dbl)) {
                			 isXmlValidCodePoint = true; 
                		 }
                	 }
                	 else {
                		 if (isXML10ValidCodepoint((int)dbl)) {
                			 isXmlValidCodePoint = true; 
                		 }
                	 } 
                	                 	 
                	 if (isXmlValidCodePoint) {
               		     char[] charArr = Character.toChars((int)dbl);
               		     strBuff.append(String.valueOf(charArr));  
               	     }
               	     else {        		   
               		     throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
       																							        				     + "as an argument, an invalid XML character "
       																							        				     + "codepoint " + (int)dbl + ".", srcLocator);
               	     }
                 }
                 else {
                	 throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);   
                 }
              }
              else if (xobj0 instanceof XMLNodeCursorImpl) {
                 XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xobj0;
                 
                 if (xmlNodeCursorImpl.getLength() == 1) {
                    String str1 = xmlNodeCursorImpl.str();
                    
                    double dbl = 0.0;
                    
                    try {
                       dbl = (Double.valueOf(str1)).doubleValue();
                    }
                    catch (NumberFormatException ex) {
                       throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-numeric codepoint value.", srcLocator);
                    }
                    
                    if (dbl == (int)dbl) {
                    	boolean isXmlValidCodePoint = false;
                    	
                    	if (isXmL11Support) {
                    		if (isXML11ValidCodepoint((int)dbl)) {
                    			isXmlValidCodePoint = true; 
                    		}
                    	}
                    	else {
                    		if (isXML10ValidCodepoint((int)dbl)) {
                    			isXmlValidCodePoint = true; 
                    		}
                    	}
                    	
                    	if (isXmlValidCodePoint) {
                  		   char[] charArr = Character.toChars((int)dbl);
                  		   strBuff.append(String.valueOf(charArr));  
                  	    }
                  	    else {        		   
                  		   throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
          																							        				   + "as an argument, an invalid XML character "
          																							        				   + "codepoint " + (int)dbl + ".", srcLocator);
                  	    }
                    }
                    else {
                        throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);   
                    }
                 }
                 else {
                	throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a sequence that has an xdm node with size not equal to one.", srcLocator); 
                 }
              }
              else {
                 String str1 = xobj0.str();
                 
                 try {
                    double dbl = (Double.valueOf(str1)).doubleValue();
                    
                    if (dbl == (int)dbl) {
                    	boolean isXmlValidCodePoint = false;
                    	
                    	if (isXmL11Support) {
                    		if (isXML11ValidCodepoint((int)dbl)) {
                    			isXmlValidCodePoint = true; 
                    		}
                    	}
                    	else {
                    		if (isXML10ValidCodepoint((int)dbl)) {
                    			isXmlValidCodePoint = true; 
                    		}
                    	} 
                    	
                    	if (isXmlValidCodePoint) {
                 		   char[] charArr = Character.toChars((int)dbl);
                 		   strBuff.append(String.valueOf(charArr));  
                 	    }
                 	    else {        		   
                 		   throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
         																							        				   + "as an argument, an invalid XML character "
         																							        				   + "codepoint " + (int)dbl + ".", srcLocator);
                 	    }
                    }
                    else {
                        throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);   
                    }
                 }
                 catch (NumberFormatException ex) {
                	throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-numeric codepoint value.", srcLocator);
                 }
              }
           }
        }
        else if (xObj instanceof XMLNodeCursorImpl) {            
           XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj;           
           DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
            
           int nextNode = DTM.NULL;
           
           while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
               XMLNodeCursorImpl xNodeSetItem = new XMLNodeCursorImpl(nextNode, xctxt);
               String nodeStrValue = xNodeSetItem.str();
               
               double dbl = 0.0;
               
               try {
                  dbl = (Double.valueOf(nodeStrValue)).doubleValue();
               }
               catch (NumberFormatException ex) {
            	  throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator); 
               }
               
               if (dbl == (int)dbl) {
            	   boolean isXmlValidCodePoint = false;
            	   
            	   if (isXmL11Support) {
            		   if (isXML11ValidCodepoint((int)dbl)) {
            			   isXmlValidCodePoint = true; 
            		   }
            	   }
            	   else {
            		   if (isXML10ValidCodepoint((int)dbl)) {
            			   isXmlValidCodePoint = true; 
            		   }
            	   } 
            	   
            	   if (isXmlValidCodePoint) {
            		   char[] charArr = Character.toChars((int)dbl);
            		   strBuff.append(String.valueOf(charArr));  
            	   }
            	   else {        		   
            		   throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
    																							        				   + "as an argument, an invalid XML character "
    																							        				   + "codepoint " + (int)dbl + ".", srcLocator);
            	   } 
               }
               else {
            	   throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);   
               }
           }
        }
        else {
           String str1 = XslTransformEvaluationHelper.getStrVal(xObj);
           
           double dbl = 0.0;
           
           try {
              dbl = (Double.valueOf(str1)).doubleValue();
           }
           catch (NumberFormatException ex) {
        	  throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator); 
           }
           
           if (dbl == (int)dbl) {
        	   boolean isXmlValidCodePoint = false;
        	   
        	   if (isXmL11Support) {
        		   if (isXML11ValidCodepoint((int)dbl)) {
        			   isXmlValidCodePoint = true; 
        		   }
        	   }
        	   else {
        		   if (isXML10ValidCodepoint((int)dbl)) {
        			   isXmlValidCodePoint = true; 
        		   }
        	   } 
        	   
        	   if (isXmlValidCodePoint) {
        		   char[] charArr = Character.toChars((int)dbl);
        		   strBuff.append(String.valueOf(charArr));  
        	   }
        	   else {        		   
        		   throw new TransformerException("FOCH0001 : An XPath 3.1 function 'codepoints-to-string' is supplied "
																							        				   + "as an argument, an invalid XML character "
																							        				   + "codepoint " + (int)dbl + ".", srcLocator);
        	   }
           }
           else {
        	   throw new TransformerException("XPTY0004 : An XPath 3.1 function 'codepoints-to-string' is supplied, with a non-integer codepoint value.", srcLocator);   
           }
        }
       
        result = strBuff.toString(); 
       
        return result; 
    }
    
    /**
     * Method definition, to check whether the supplied integer
     * value is an XML 1.0 valid code point value.
     * 
     * @param intValue1                The supplied integer value
     * @return                         Boolean value true or false
     */
    private boolean isXML10ValidCodepoint(int intValue1) {
        
    	boolean result = false;

    	try {
    		if (XMLChar.isValid(intValue1)) {
    			result = true;
    		}
    	}
    	catch (Exception ex) {
    		// No op	
    	}

    	return result;
    }
    
    /**
     * Method definition, to check whether the supplied integer
     * value is an XML 1.1 invalid code point value.
     * 
     * @param intValue1                The supplied integer value
     * @return                         Boolean value true or false
     */
    private boolean isXML11ValidCodepoint(int intValue1) {
        
    	boolean result = false;

    	try {
    		if (XML11Char.isXML11Valid(intValue1)) {
    			result = true;
    		}
    	}
    	catch (Exception ex) {
    		// No op	
    	}

    	return result;
    }

}
