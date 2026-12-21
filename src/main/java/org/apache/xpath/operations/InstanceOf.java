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
package org.apache.xpath.operations;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemParam;
import org.apache.xalan.templates.ElemTemplateElement;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.xslt.util.StringUtil;
import org.apache.xalan.xslt.util.XslTransformData;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xerces.impl.dv.InvalidDatatypeValueException;
import org.apache.xerces.impl.dv.XSSimpleType;
import org.apache.xerces.impl.dv.xs.AnyURIDV;
import org.apache.xerces.impl.dv.xs.XSSimpleTypeDecl;
import org.apache.xerces.xs.XSAttributeDeclaration;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSModel;
import org.apache.xerces.xs.XSTypeDefinition;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.utils.PrefixResolver;
import org.apache.xml.utils.PrefixResolverDefault;
import org.apache.xml.utils.QName;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.compiler.FunctionTable;
import org.apache.xpath.compiler.XPathParser;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.composite.XPathSequenceType;
import org.apache.xpath.composite.XPathSequenceTypeArrayTest;
import org.apache.xpath.composite.XPathSequenceTypeFunctionTest;
import org.apache.xpath.composite.XPathSequenceTypeKindTest;
import org.apache.xpath.composite.XPathSequenceTypeMapTest;
import org.apache.xpath.composite.XPathSequenceTypeSupport;
import org.apache.xpath.composite.XPathSequenceTypeSupport.OccurrenceIndicator;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.FunctionOneArg;
import org.apache.xpath.objects.XPath3FunctionItem;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XBoolean;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNodeSetForDOM;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathMap;
import org.apache.xpath.objects.XString;
import org.apache.xpath.objects.XdmAttributeItem;
import org.apache.xpath.types.XMLAttribute;
import org.apache.xpath.types.XSBase64Binary;
import org.apache.xpath.types.XSByte;
import org.apache.xpath.types.XSGDay;
import org.apache.xpath.types.XSGMonth;
import org.apache.xpath.types.XSGMonthDay;
import org.apache.xpath.types.XSGYear;
import org.apache.xpath.types.XSGYearMonth;
import org.apache.xpath.types.XSHexBinary;
import org.apache.xpath.types.XSID;
import org.apache.xpath.types.XSIdRef;
import org.apache.xpath.types.XSLanguage;
import org.apache.xpath.types.XSNCName;
import org.apache.xpath.types.XSName;
import org.apache.xpath.types.XSNegativeInteger;
import org.apache.xpath.types.XSNmToken;
import org.apache.xpath.types.XSNonNegativeInteger;
import org.apache.xpath.types.XSNonPositiveInteger;
import org.apache.xpath.types.XSPositiveInteger;
import org.apache.xpath.types.XSShort;
import org.apache.xpath.types.XSUnsignedByte;
import org.apache.xpath.types.XSUnsignedInt;
import org.apache.xpath.types.XSUnsignedLong;
import org.apache.xpath.types.XSUnsignedShort;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import xml.xpath31.processor.types.XSAnyURI;
import xml.xpath31.processor.types.XSBoolean;
import xml.xpath31.processor.types.XSDate;
import xml.xpath31.processor.types.XSDateTime;
import xml.xpath31.processor.types.XSDayTimeDuration;
import xml.xpath31.processor.types.XSDecimal;
import xml.xpath31.processor.types.XSDouble;
import xml.xpath31.processor.types.XSDuration;
import xml.xpath31.processor.types.XSFloat;
import xml.xpath31.processor.types.XSInt;
import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSLong;
import xml.xpath31.processor.types.XSNormalizedString;
import xml.xpath31.processor.types.XSNumericType;
import xml.xpath31.processor.types.XSQName;
import xml.xpath31.processor.types.XSString;
import xml.xpath31.processor.types.XSTime;
import xml.xpath31.processor.types.XSToken;
import xml.xpath31.processor.types.XSUntyped;
import xml.xpath31.processor.types.XSUntypedAtomic;
import xml.xpath31.processor.types.XSYearMonthDuration;

/**
 * Class definition, to implement XPath 3.1 operator 'instance of'.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class InstanceOf extends XPathOperator
{

   private static final long serialVersionUID = -5941900193967481806L;
   
   /**
    * An XSL StylesheetRoot object instance.
    */
   private StylesheetRoot m_stylesheetRoot = XslTransformData.m_stylesheetRoot;

   /**
    * Apply an XPath operator to its two operands, and return the result.
    *
    * @param left  non-null reference to an XPath operator's evaluated 
    *              first operand.              
    * @param right non-null reference to an XPath operator's evaluated 
    *              second operand.
    *
    * @return non-null reference to an XObject object instance, that 
    *         represents the result of XPath operator evaluation. 
    *
    * @throws javax.xml.transform.TransformerException
    */
  public XObject operate(XObject left, XObject right) 
                                                     throws javax.xml.transform.TransformerException
  {            
            
      XObject result = null;
      
      XPathContext xctxt = getXPathContext(); 
      
      //ResultSequence rSeq2 = ((XMLNodeCursorImpl)left).getFuncItemSeq();
      // to do
      
      List<XMLNSDecl> nsPrefixTable = null;	  		       
      
      PrefixResolver prefixResolver = xctxt.getNamespaceContext();
      
      if (prefixResolver == null) {
    	  prefixResolver = getXMLNsPrefixResolver();
      }
      
      if (m_stylesheetRoot != null) {
    	  nsPrefixTable = m_stylesheetRoot.getPrefixTable();
      }
      else {
    	  PrefixResolverDefault xmlNsPrefixResolver = (PrefixResolverDefault)(getXMLNsPrefixResolver());
    	  nsPrefixTable = xmlNsPrefixResolver.getPrefixTable();
      } 
      
      if (left.getCastAsType() != null) {
    	  XPathSequenceType xpathSeqTypeData1 = left.getCastAsType();    	 
    	  XPathSequenceType xpathSeqTypeData2 = (XPathSequenceType)right;

    	  int builtInSeqType1 = xpathSeqTypeData1.getBuiltInSequenceType();
    	  int builtInSeqType2 = xpathSeqTypeData2.getBuiltInSequenceType();

    	  if (builtInSeqType1 != 0) {
    		  if (builtInSeqType1 == builtInSeqType2) {
    			  result = XBoolean.S_TRUE;
    		  }
    		  else {
    			  result = XBoolean.S_FALSE;
    		  }

    		  return result;
    	  }
      }
      
      if (left instanceof XNumber) {
    	 left = XslTransformEvaluationHelper.getXNumberNormalizedValue((XNumber)left);  
      }
      
      if (left instanceof XSNumericType) {
    	  XSNumericType xsNumericType = (XSNumericType)left;

    	  XObject xObj = xsNumericType.getXObject();

    	  if (xObj != null) {
    		  left = xObj;  
    	  }
      }
      
      if (left instanceof ResultSequence) {
    	 ResultSequence rSeq = (ResultSequence)left;
    	 
    	 ResultSequence rSeqNew = new ResultSequence();
    	 
    	 int size1 = rSeq.size();    	     	 
    	 
    	 for (int idx = 0; idx < size1; idx++) {
    		XObject xObj = rSeq.item(idx);
    		
    		if (xObj instanceof XNumber) {
    		   xObj = XslTransformEvaluationHelper.getXNumberNormalizedValue((XNumber)xObj);
    		}

    		rSeqNew.add(xObj);
    	 }
    	 
    	 XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;
    	 int occrIndicator = xpathSeqTypeData.getItemTypeOccurrenceIndicator();
    	 
         if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.EMPTY_SEQUENCE) {
        	 result = xdmTypeEmptySequenceCheck(size1);
        	 
        	 return result;
    	 }

    	 boolean isSeqCardinalityOk = XPathSequenceTypeSupport.isXdmSequenceCardinalityOk(size1, occrIndicator);
    	 
    	 if (!isSeqCardinalityOk) {
    		 result = XBoolean.S_FALSE;

    		 return result; 
    	 }
    	 
    	 if (size1 != 1) {    	 
    	    left = rSeqNew;
    	 }
    	 else {
    		left = rSeqNew.item(0);  
    	 }
      }
      
      if (left instanceof XMLNodeCursorImpl) {
    	 int size1 = ((XMLNodeCursorImpl)left).getLength();
    	 
    	 XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;
    	 int occrIndicator = xpathSeqTypeData.getItemTypeOccurrenceIndicator();
    	 
    	 if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.EMPTY_SEQUENCE) {
    		 result = xdmTypeEmptySequenceCheck(size1);
    		 
    		 return result;
    	 }

    	 boolean isSeqCardinalityOk = XPathSequenceTypeSupport.isXdmSequenceCardinalityOk(size1, occrIndicator);
    	 
    	 if (!isSeqCardinalityOk) {
    		 result = XBoolean.S_FALSE;

    		 return result; 
    	 }
      }
      
      if (left instanceof XSInteger) {
    	  XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;

    	  if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER) {
    		  result = XBoolean.S_TRUE;

    		  return result;
    	  }
      }
      
      if (left instanceof XSDecimal) {
    	  XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;

    	  if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DECIMAL) {
    		  result = XBoolean.S_TRUE;

    		  return result;
    	  }    	  
    	  else if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER) {
    		  result = XBoolean.S_FALSE;

    		  return result;
    	  }
      }
      
      if (left instanceof XSFloat) {
    	  XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;

    	  if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_FLOAT) {
    		  result = XBoolean.S_TRUE;

    		  return result;
    	  }
    	  else if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DECIMAL) {
    		  result = XBoolean.S_FALSE;

    		  return result;
    	  }    	  
    	  else if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER) {
    		  result = XBoolean.S_FALSE;

    		  return result;
    	  }
      }
      
      if (left instanceof XSDouble) {
    	 XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;
    	 
    	 if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DOUBLE) {
    		 result = XBoolean.S_TRUE;

    		 return result;
    	 }
    	 else if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DECIMAL) {
    		 result = XBoolean.S_FALSE;

    		 return result;
    	 }    	  
    	 else if (xpathSeqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER) {
    		 result = XBoolean.S_FALSE;

    		 return result;
    	 }
      }            
      
      if (left instanceof XPathMap) {
    	 /**
    	  * XSL transform, XPath sequence type function test to, XPath 
    	  * sequence type map test, if XPath sequence type function test 
    	  * complies to the required form.
    	  * 
    	  * For e.g, an xdm map instance, may be equivalently valid with 
    	  * both of following XPath sequence type expressions:
    	  * 
    	  * map(xs:string, xs:integer*)
    	  * 
    	  * function(xs:string) as item()*
    	  */
    	  
    	 XPathSequenceType xpathSeqTypeData = (XPathSequenceType)right;
    	 
    	 XPathSequenceTypeFunctionTest xpathSeqTypeFuncTest = xpathSeqTypeData.getSequenceTypeFunctionTest();
    	 
    	 if (xpathSeqTypeFuncTest != null) {
    		List<java.lang.String> list1 = xpathSeqTypeFuncTest.getTypedFunctionTestParamSpecList();
    		java.lang.String funcReturnTypeStr = xpathSeqTypeFuncTest.getTypedFunctionTestReturnType();
    		
    		if (list1.size() == 1) {    		   
    		   java.lang.String xpathExprStr = list1.get(0);    		   
    		   
    		   xpathExprStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xpathExprStr, nsPrefixTable);
    		   
    		   XPath xpathObj = new XPath(xpathExprStr, this, prefixResolver, XPath.SELECT, null, true);
    		   
    		   XObject xObj = xpathObj.execute(xctxt, DTM.NULL, prefixResolver);    		       		       		       		  
    		   
    		   XPathSequenceType xpathSeqTypeData1 = (XPathSequenceType)xObj;
    		   
    		   XPathSequenceTypeMapTest sequenceTypeMapTest = new XPathSequenceTypeMapTest(); 
    		   
    		   sequenceTypeMapTest.setKeySequenceTypeData(xpathSeqTypeData1);
    		   
    		   funcReturnTypeStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(funcReturnTypeStr, nsPrefixTable);
    		   
    		   if (prefixResolver == null) {
     		      xpathObj = new XPath(funcReturnTypeStr, this, getXMLNsPrefixResolver(), XPath.SELECT, null, true);
     		      
     		      xObj = xpathObj.execute(xctxt, DTM.NULL, getXMLNsPrefixResolver());
     		   }
     		   else {
     			  xpathObj = new XPath(funcReturnTypeStr, this, prefixResolver, XPath.SELECT, null, true);
     			  
     			  xObj = xpathObj.execute(xctxt, DTM.NULL, prefixResolver);
     		   } 
    		   
    		   XPathSequenceType xpathSeqTypeData2 = (XPathSequenceType)xObj;
    		   
    		   sequenceTypeMapTest.setValueSequenceTypeData(xpathSeqTypeData2);
    		   
    		   xpathSeqTypeData = new XPathSequenceType();
    		   xpathSeqTypeData.setSequenceTypeMapTest(sequenceTypeMapTest);
    		   
    		   right = xpathSeqTypeData; 
    		}
    		else {
    		   result = XBoolean.S_FALSE;
    		   
    		   return result;
    		}
    	 }
      }
	  
      XPathSequenceType seqTypedData = null;      
      XPathSequenceType castAsType = left.getCastAsType();
      
      if (castAsType != null) {    	  
    	  if (castAsType.equal((XPathSequenceType)right)) {
    		 result = XBoolean.S_TRUE; 
    	  }
    	  else {
    		 result = XBoolean.S_FALSE; 
    	  }
    	  
    	  return result;
      }
      else {    	  	  	  
    	  seqTypedData = (XPathSequenceType)right;  
      }
      
      int xsBuiltInSeqType = seqTypedData.getBuiltInSequenceType();      
      XPathSequenceTypeKindTest sequenceTypeKindTest = seqTypedData.getSequenceTypeKindTest();
      int seqTypeOccurenceIndicator = seqTypedData.getItemTypeOccurrenceIndicator();
      
      int xsBuiltInType = seqTypedData.getBuiltInSequenceType();
      
      if (sequenceTypeKindTest != null) {
    	 if (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND) {
    		if (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) {
    		   result = XBoolean.S_TRUE;
    		   
    		   return result;
    		}
    	 }
      }
      
      if (xsBuiltInType == XPathSequenceTypeSupport.XS_NUMERIC) {
    	 if ((left instanceof XSNumericType) || (left instanceof XNumber)) {
    		return XBoolean.S_TRUE; 
    	 }
      }
      
      if (xsBuiltInType == XPathSequenceTypeSupport.XS_INTEGER) {
    	  if (left instanceof XNumber) {
    		  XNumber xNumber = (XNumber)left;
    		      		      		      		      		  
    		  XSInteger xsInteger = xNumber.getXsInteger();
    		  
    		  if (xsInteger != null) {
    			 return XBoolean.S_TRUE; 
    		  }
    		  
    		  XSDouble xsDouble = xNumber.getXsDouble();
    		  
    		  if (xsDouble != null) {
    			 return XBoolean.S_FALSE; 
    		  }
    		  
    		  XSDecimal xsDecimal = xNumber.getXsDecimal();
    		  
    		  if (xsDecimal != null) {
    			  double dbl = xsDecimal.doubleValue();
    			  
    			  if ((dbl == (int)dbl) || (dbl == (long)dbl)) {
    				  return XBoolean.S_TRUE; 
    			  }
    			  else {
    				  return XBoolean.S_FALSE; 
    			  } 
    		  }
    		  
    		  double dbl = xNumber.num();
    		  
    		  if ((dbl == (int)dbl) || (dbl == (long)dbl)) {
    			  return XBoolean.S_TRUE; 
    		  }
    		  else {
    			  return XBoolean.S_FALSE; 
    		  }
    	  }    	  
    	  else if (left instanceof XSDouble) {    		  
    		  return XBoolean.S_FALSE;
    	  }    	  
    	  else if (left instanceof XSFloat) {    		  
    		  return XBoolean.S_FALSE;
    	  }    	  
    	  else if (left instanceof XSDecimal) {
    		  XSDecimal xsDecimal = (XSDecimal)left;
    		  double dbl = xsDecimal.doubleValue();
    		  
    		  if ((dbl == (int)dbl) || (dbl == (long)dbl)) {
    			  return XBoolean.S_TRUE; 
    		  }
    		  else {
    			  return XBoolean.S_FALSE; 
    		  }
    	  }
      }  
      else if (xsBuiltInType == XPathSequenceTypeSupport.XS_DECIMAL) {
    	  if ((left instanceof XNumber) || (left instanceof XSDouble) || (left instanceof XSFloat)) {
    		 return XBoolean.S_TRUE; 
    	  }
      }            
      
      if (left instanceof XdmAttributeItem) {
    	  if ((sequenceTypeKindTest != null) && (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ATTRIBUTE_KIND) ||
    			                                (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
    		  result = XBoolean.S_TRUE;
    	  }
    	  else {
    		  result = XBoolean.S_FALSE;
    	  }
    	  
    	  return result;
      }
      else if (left instanceof XPath3FunctionItem) {    	      	  
    	  left = xslTrfElemFunctionItemToInlineFuncExpr((XPath3FunctionItem)left, prefixResolver, xctxt);
      }
      else if (left instanceof XPath3NamedFunctionReference) {
    	  result = xslInstanceOfCheckNamedFuncRef((XPath3NamedFunctionReference)left, nsPrefixTable, prefixResolver, 
    			                                                                                                  seqTypedData, xctxt);
    	  
    	  return result;
      }
      
      if (left instanceof XSQName) {
    	 java.lang.String localPart = ((XSQName)left).getLocalPart();
    	 
    	 if ((Constants.ANONYMOUS_FUNCTION).equals(localPart)) {
    		 left = new ResultSequence(); 
    	 }
      }
      
      if (left instanceof ResultSequence) {
    	 int rSeqLength = ((ResultSequence)left).size();    	 
    	 
    	 if (rSeqLength == 0) {
    		 if ((seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE) || 
    				                                                                 (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY)) {
    			 result = XBoolean.S_TRUE; 
    		 }
    		 else if (xsBuiltInSeqType == XPathSequenceTypeSupport.EMPTY_SEQUENCE) {
    			 result = XBoolean.S_TRUE;
    		 }
    		 else if (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ABSENT) {
    			 result = XBoolean.S_FALSE;
    		 }
    		 
    		 return result;
         }
    	 else if ((sequenceTypeKindTest != null) && (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
    		 if (rSeqLength == 1) {
    			 result = XBoolean.S_TRUE;
    		 }
    		 else if ((seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) ||
    				  (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY)) {
    			 // here, rSeqLength > 1
    			 result = XBoolean.S_TRUE; 
    		 }
    		 else {
    			 result = XBoolean.S_FALSE;  
    		 }
    		 
    		 return result;
    	 }
      }
      
      boolean isInstanceOfResult = false;
      
      try {    	 
    	 if (left instanceof XPathInlineFunction) {    		
    		List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
    		
            XObject xObj = XPathSequenceTypeSupport.castXdmValueToAnotherType(left, null, seqTypedData, xctxt, prefixTable);            
            
            if (xObj != null) {
               isInstanceOfResult = true;	
            }
         }
    	 else if (left instanceof XNodeSetForDOM) {
    		XNodeSetForDOM xNodeSetForDOM = (XNodeSetForDOM)left;
    		int nodeHandle = xNodeSetForDOM.asNode(xctxt);
    		DTM dtm = xctxt.getDTM(nodeHandle);
    		Node node = dtm.getNode(nodeHandle);
    		java.lang.String xmlStr = XslTransformEvaluationHelper.serializeXmlDomElementNode(node);
    		xmlStr = xmlStr.trim();
    		
    		if ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>".equals(xmlStr)) {
    			// XPath 'instance of' operator's lhs is an empty sequence    			
    			boolean isSequenceCardinalityOk = false;    			
    			
    			if ((seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE) || 
    				                                                                                       (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY)) {
    				isSequenceCardinalityOk = true; 
    			}
    			else if (xsBuiltInSeqType == XPathSequenceTypeSupport.EMPTY_SEQUENCE) {
    				isSequenceCardinalityOk = true;
    			}
    			else if (seqTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ABSENT) {
    				isSequenceCardinalityOk = false;
    			}    			

    			if (isSequenceCardinalityOk) {
    				result = XBoolean.S_TRUE;
    			}
    			else {
    				result = XBoolean.S_FALSE;
    			}
    			
    			return result;
    		}
    		
    		left = left.getFresh();
    	 }
         
    	 if (!isInstanceOfResult) {
    		 if ((left instanceof XMLNodeCursorImpl) && (xsBuiltInSeqType == XPathSequenceTypeSupport.XS_QNAME)) {
    			 java.lang.String str1 = ((XMLNodeCursorImpl)left).str();
    			 
    			 java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\{.{1,}\\}.{1,}");
    			 java.util.regex.Matcher matcher = pattern.matcher(str1);
    			 
    			 if (matcher.matches()) {
    				 isInstanceOfResult = true; 
    			 }    			 
    		 }
    		 else {
    		     isInstanceOfResult = isInstanceOf(left, seqTypedData);
    		 }
    	 }
      }
      catch (Exception ex) {    	 
    	 isInstanceOfResult = false; 
      }
      
      result = (isInstanceOfResult ? XBoolean.S_TRUE : XBoolean.S_FALSE);  
      
      return result;
  }
  
  /**
   * Method definition, to check whether, an xdm value is an instance
   * of a specified xdm sequence type.
   * 
   * @param xdmValue				                The supplied xdm value
   * @param seqTypeData                             The supplied xdm sequence 
   *                                                type information.
   * @return                                        Boolean value true or false
   * @throws ParserConfigurationException
   * @throws SAXException
   * @throws IOException
   * @throws TransformerException
   * @throws Exception
   */
  private boolean isInstanceOf(XObject xdmValue, XPathSequenceType seqTypeData) 
		                                                                    throws ParserConfigurationException, SAXException, 
                                                                                   IOException, TransformerException, Exception {
    
      boolean isInstanceOf = false;
      
      XPathSequenceTypeKindTest sequenceTypeKindTest = seqTypeData.getSequenceTypeKindTest();
      
      final int seqTypeOccrIndicator = seqTypeData.getItemTypeOccurrenceIndicator();
      
      boolean isXdmValueString = ((xdmValue instanceof XString) || (xdmValue instanceof XSString));  
      
      if (isXdmValueString && "".equals(XslTransformEvaluationHelper.getStrVal(xdmValue)) && (((sequenceTypeKindTest != null) && (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.DOCUMENT_KIND)) 
    		                                                                              && ((seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE) || 
    		                                                                                  (seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY)))) {
    	  isInstanceOf = true;
      }      
      else if ((xdmValue instanceof XSUntypedAtomic) && (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNTYPED_ATOMIC)) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSUntyped) && (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNTYPED)) {
          isInstanceOf = true;
      }
      else if (isXdmValueString && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) || 
									(seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XString) || (xdmValue instanceof XSNormalizedString)) && 
    		                                                ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
												             (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
												             (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XString) || (xdmValue instanceof XSToken)) && 
	    		                                           ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
	    		                                            (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
	    		                                            (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||		 
	    		                                            (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSAnyURI) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_URI) || 
    		                                      (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSQName) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_QNAME) || 
                                                 (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XBoolean) || (xdmValue instanceof XSBoolean)) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.BOOLEAN) || 
    		                                                                           (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (xdmValue instanceof XNumber) {          
    	  if (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE) {
    		 isInstanceOf = true;
    	  }
    	  else if ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DECIMAL) ||
    			   (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DOUBLE)) {
             isInstanceOf = true; 
          }
          else {
             double doubleVal = ((XNumber)xdmValue).num();
             
             if ((doubleVal == (int)doubleVal) && (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER)) {
            	 isInstanceOf = true; 
             }
             else if ((doubleVal == (float)doubleVal) && (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_FLOAT)) {
            	 isInstanceOf = true; 
             }
          }    	  
      }
      else if ((xdmValue instanceof XSDouble) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DOUBLE) || 
    		                                      (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
         isInstanceOf = true; 
      }
      else if ((xdmValue instanceof XSFloat) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_FLOAT) || 
    		                                     (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XSInteger) || (xdmValue instanceof XSNonNegativeInteger) || 
									    		   (xdmValue instanceof XSPositiveInteger) || (xdmValue instanceof XSNonPositiveInteger) || 
									    		   (xdmValue instanceof XSNegativeInteger) || (xdmValue instanceof XSLong) || 
									    		   (xdmValue instanceof XSInt) || (xdmValue instanceof XSShort)) && 
									    		   ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INTEGER) ||                                                   
									                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {          
    	  isInstanceOf = true;                    
      }
      else if (((xdmValue instanceof XSLong) || (xdmValue instanceof XSInt) || (xdmValue instanceof XSShort)) && 
    		                                      ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_LONG) || 
                                                   (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {          
    	  isInstanceOf = true;
      }
      else if (((xdmValue instanceof XSInt) || (xdmValue instanceof XSShort)) && 
    		                                     ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_INT) || 
    		                                      (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {    	  
    	  isInstanceOf = true;
      }      
      else if ((xdmValue instanceof XSShort) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_SHORT) || 
                                                 (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSByte) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_BYTE) || 
                                                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSUnsignedLong) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNSIGNED_LONG) || 
                                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSUnsignedInt) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNSIGNED_INT) || 
                                                       (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSUnsignedShort) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNSIGNED_SHORT) || 
                                                         (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSUnsignedByte) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_UNSIGNED_BYTE) || 
                                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XSNonNegativeInteger) || (xdmValue instanceof XSPositiveInteger)) && 
    		                                                   ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NON_NEGATIVE_INTEGER) || 
                                                                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {    	  
    	  isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSPositiveInteger) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_POSITIVE_INTEGER) || 
                                                           (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if (((xdmValue instanceof XSNonPositiveInteger) || (xdmValue instanceof XSNegativeInteger)) && 
												    		   ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NON_POSITIVE_INTEGER) || 
												                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSNegativeInteger) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NEGATIVE_INTEGER) || 
                                                           (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }      
      else if ((xdmValue instanceof XSDecimal) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DECIMAL) || 
    		                                       (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSDate) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DATE) || 
    		                                    (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSDateTime) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DATETIME) || 
    		                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSTime) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TIME) || 
    		                                    (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSDuration) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DURATION) || 
    		                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSDayTimeDuration) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_DAYTIME_DURATION) || 
    		                                               (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSYearMonthDuration) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_YEARMONTH_DURATION) || 
    		                                                 (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;
      }
      else if ((xdmValue instanceof XSGYearMonth) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_GYEAR_MONTH) ||
    		                                          (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSGYear) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_GYEAR) ||
    		                                     (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSGMonthDay) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_GMONTH_DAY) ||
    		                                         (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSGDay) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_GDAY) ||
    		                                    (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSGMonth) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_GMONTH) ||
    		                                      (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSBase64Binary) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_BASE64BINARY) ||
                                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSHexBinary) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_HEXBINARY) ||
                                                     (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSLanguage) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_LANGUAGE) ||
    		                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
    		                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
    		                                        (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
                                                    (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSName) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NAME) ||
								                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
								                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
								                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
								                (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSNCName) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NCNAME) || 
    		                                      (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NAME) ||
                                                  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
                                                  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
                                                  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
                                                  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSNmToken) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NMTOKEN) ||
									               (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
									               (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
									               (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
									               (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSID) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ID) ||
								    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NCNAME) || 
								    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NAME) || 
								    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
								              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
								              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
								              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if ((xdmValue instanceof XSIdRef) && ((seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_IDREF) ||
    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NCNAME) || 
    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NAME) || 
    		  (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.STRING) ||
              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_NORMALIZED_STRING) ||
              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_TOKEN) ||
              (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.XS_ANY_ATOMIC_TYPE))) {
          isInstanceOf = true;  
      }
      else if (xdmValue instanceof XMLNodeCursorImpl) {
    	  xdmValue = xdmValue.getFresh();
    	  XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xdmValue;
    	  
    	  if (xmlNodeCursorImpl.m_is_for_each_group) {
    		  // This XMLNodeCursorImpl object is constructed via xsl:for-each-group 
    		  // instruction, to group a sequence of atomic values.
    		  
    		  DTMCursorIterator iter = xmlNodeCursorImpl.getContainedIter();    	  
    		  
    		  int nextNode = iter.nextNode();
    		  
    		  DTM dtm = iter.getDTM(nextNode);
    		  
    		  short nodeType = dtm.getNodeType(nextNode);
    		  
    		  if (nodeType == DTM.TEXT_NODE) {
    			  Node nodeObj = dtm.getNode(nextNode);
    			  java.lang.String nodeStrValue = nodeObj.getNodeValue();
    			  Double dblValue = null;
    			  XObject xObj = null;
    			 
    			  try {
    				  dblValue = Double.valueOf(nodeStrValue);
    			  }
    			  catch (NumberFormatException ex) {
    				  // no op 
    			  }

    			  if (dblValue != null) {
    				  xObj = new XSDecimal(BigDecimal.valueOf(dblValue));
    			  }
    			  else {
    				  xObj = new XSString(nodeStrValue);;  
    			  }

    			  XObject result = XPathSequenceTypeSupport.castXdmValueToAnotherType(xObj, seqTypeData, true);
    			  
    			  if (result != null) {
    				  isInstanceOf = true; 
    			  }
    		  }
    	  }
    	  else {    		 
             isInstanceOf = isNodesetInstanceOfType((XMLNodeCursorImpl)xdmValue, seqTypeData);
    	  }
      }
      else if (xdmValue instanceof ResultSequence) {
          isInstanceOf = isSequenceInstanceOfType((ResultSequence)xdmValue, seqTypeData); 
      }
      else if (xdmValue instanceof XPathMap) {
    	  isInstanceOf = isXdmMapConformsWithSeqType((XPathMap)xdmValue, seqTypeData);
      }
      else if (xdmValue instanceof XPathArray) {
    	  isInstanceOf = isXdmArrayConformsWithSeqType((XPathArray)xdmValue, seqTypeData);
      }
      else if (xdmValue instanceof XMLAttribute) {
    	  XMLAttribute xmlAttribute = (XMLAttribute)xdmValue;
    	  java.lang.String localName = xmlAttribute.getLocalName();
    	  java.lang.String nsUri = xmlAttribute.getNamespaceUri();
    	  QName attrQName = new QName(nsUri, localName);
    	  XPathSequenceTypeKindTest seqTypeKindTest = seqTypeData.getSequenceTypeKindTest();
    	  
    	  if (seqTypeKindTest != null) {
    		  if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.NODE_KIND) || (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
    			  isInstanceOf = true; 
    		  }
    		  else if (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ATTRIBUTE_KIND) {
    			  java.lang.String expectedLocalName = seqTypeKindTest.getNodeLocalName();    		 
    			  
    			  if ((expectedLocalName != null) && !"".equals(expectedLocalName)) {
    				  java.lang.String expectedNsUri = seqTypeKindTest.getNodeNsUri();
    				  QName expectedQName = new QName(expectedNsUri, expectedLocalName);
    				  
    				  if (attrQName.equals(expectedQName)) {
    					  isInstanceOf = true;
    				  }
    			  }
    			  else {
    				  isInstanceOf = true;
    			  }
    		  }
    	  }
      }
      else if ((sequenceTypeKindTest != null) && (sequenceTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
    	  if (xdmValue instanceof ResultSequence) {
    		 ResultSequence rSeq = (ResultSequence)xdmValue;
    		 int rSeqSize = rSeq.size();
    		 
    		 if ((rSeqSize == 0) && ((seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) || 
    				                 (seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE))) {
    			isInstanceOf = true; 
    		 }
    		 else if (rSeqSize == 1) {
    			isInstanceOf = true; 
    		 }
    		 else if ((seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) ||
    				  (seqTypeOccrIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY)) {
    			 // here, rSeqSize > 1
    			 isInstanceOf = true; 
    		 }
    	  }
    	  else {
    		 isInstanceOf = true; 
    	  }
      }
    
      return isInstanceOf;
  }

  
  /**
   * Method definition, to check whether, an xdm nodeset is an
   * instance of a specified xdm sequence type. 
   * 
   * @param nodeSet										The specified xdm nodeset
   * @param seqTypeData                                 The specified xdm sequence 
   *                                                    type information.
   * @return                                            Boolean value true or false
   * @throws ParserConfigurationException
   * @throws SAXException
   * @throws IOException
   * @throws TransformerException
   * @throws Exception
   */
  private boolean isNodesetInstanceOfType(XMLNodeCursorImpl nodeSet, XPathSequenceType seqTypeData) throws 
                                                                         ParserConfigurationException, SAXException, 
                                                                         IOException, TransformerException, Exception {
	  
	  boolean isInstanceOf = false;
	  
	  DTMCursorIterator dtmIter = (DTMCursorIterator)((nodeSet.iter()).clone());
	  
	  int nodeSetLen = nodeSet.getLength();
	  	  	  	  
	  XPathSequenceTypeKindTest seqTypeKindTest = seqTypeData.getSequenceTypeKindTest();
	  int itemTypeOccurenceIndicator = seqTypeData.getItemTypeOccurrenceIndicator();
	  
	  if ((seqTypeKindTest != null) && (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
		  if ((nodeSetLen == 0) && ((itemTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) || 
				                                                              (itemTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_ONE))) {
			  isInstanceOf = true; 
		  }
		  else if (nodeSetLen == 1) {
			  isInstanceOf = true; 
		  }
		  else if ((itemTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ZERO_OR_MANY) ||
				   (itemTypeOccurenceIndicator == XPathSequenceTypeSupport.OccurrenceIndicator.ONE_OR_MANY)) {
			  // here, nodeSetLen > 1
			  isInstanceOf = true; 
		  }
	  }
	  else if ((nodeSetLen > 1) && ((itemTypeOccurenceIndicator == 0) || (itemTypeOccurenceIndicator == OccurrenceIndicator.ZERO_OR_ONE))) {
		  isInstanceOf = false; 
	  }
	  else {
		  dtmIter = nodeSet.iter();

		  List<Boolean> nodeSetSequenceTypeResultList = new ArrayList<Boolean>();

		  int nextNode;
		  
		  while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {			   
			  DTM dtm = dtmIter.getDTM(nextNode);
			  java.lang.String nodeName = dtm.getNodeName(nextNode);
			  java.lang.String nodeNsUri = dtm.getNamespaceURI(nextNode);
			  
			  short nodeType = dtm.getNodeType(nextNode);

			  if (nodeType == DTM.DOCUMENT_NODE) {				  
				  if ((seqTypeKindTest != null) && (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.DOCUMENT_KIND)) {					  
					  XPathSequenceTypeKindTest seqTypeSubKindTest = seqTypeKindTest.getSeqTypeSubKindTest();
					  
					  if ((seqTypeSubKindTest != null) && (seqTypeSubKindTest.getKindVal() == XPathSequenceTypeSupport.ELEMENT_KIND)) {
						  java.lang.String nodeLocalName = seqTypeSubKindTest.getNodeLocalName();
						  java.lang.String nsUri = seqTypeSubKindTest.getNodeNsUri();
						  
						  if (nodeLocalName != null) {
							  QName qName1 = new QName(nsUri, nodeLocalName);

							  int child = dtm.getFirstChild(nextNode);

							  if (dtm.getNodeType(child) == DTM.ELEMENT_NODE) {							 
								  java.lang.String localName2 = dtm.getLocalName(child);
								  java.lang.String nsUri2 = dtm.getNamespaceURI(child);
								  QName qName2 = new QName(nsUri2, localName2);

								  if (qName2.equals(qName1)) {
									  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
								  }
							  }
					      }
						  else {
							  int child = dtm.getFirstChild(nextNode);
							  
							  if (dtm.getNodeType(child) == DTM.ELEMENT_NODE) {	
								 nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
							  }
						  }
					  }
					  else {
						  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));
					  }
				  }
				  else {
					  isInstanceOf = false;
					  
					  break;
				  }
			  }
			  else if (nodeType == DTM.ELEMENT_NODE) {
				  XMLNodeCursorImpl xmlNodeCursorImpl = new XMLNodeCursorImpl(nextNode, dtmIter.getDTMManager());				  
				  
				  if (seqTypeKindTest != null) {					  
					  XPathSequenceTypeKindTest seqTypeKindTest2 = xmlNodeCursorImpl.getSeqTypeKindTest();
					  
					  if ((nodeSetLen == 1) && (seqTypeKindTest2 != null) && seqTypeKindTest2.equal(seqTypeKindTest)) {
						 return true; 
					  }
					  
					  java.lang.String elemNodeKindTestNodeName = seqTypeKindTest.getNodeLocalName();
					  
					  if (elemNodeKindTestNodeName == null || "".equals(elemNodeKindTestNodeName) || 
							  																XPathSequenceTypeSupport.STAR.equals(elemNodeKindTestNodeName)) {
						  elemNodeKindTestNodeName = nodeName;  
					  }

					  if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ELEMENT_KIND) && (nodeName.equals(elemNodeKindTestNodeName)) 
							                                                       && (XPathSequenceTypeSupport.isTwoXmlNamespaceValuesEqual(nodeNsUri, 
							                                                    		                                       seqTypeKindTest.getNodeNsUri()))) {
						  XSTypeDefinition xsTypeDefn = seqTypeData.getXsTypeDefinition();
						  
						  if (xsTypeDefn != null) {
							  XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, dtmIter.getDTMManager());
							  
							  if (XPathSequenceTypeSupport.isXdmElemNodeValidWithSchemaType(node, m_xctxt, xsTypeDefn)) {
								  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));
							  }
							  else {
								  isInstanceOf = false;
								  
								  break;
							  }
						  }
						  else if (XMLConstants.W3C_XML_SCHEMA_NS_URI.equals(seqTypeKindTest.getDataTypeNsUri())) {
							  XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, dtmIter.getDTMManager());
							  
							  /**
							   * Check whether this element node has complexContent (i.e, presence of
							   * child element or attribute). If 'yes' then instance of check will be 
							   * false for this case.
							   */
							  node = (XMLNodeCursorImpl)(node.getFresh());
							  DTMCursorIterator dtmIter1 = ((XMLNodeCursorImpl)node).iterRaw();
							  int nodeHandle = dtmIter1.nextNode();
							  DTM dtm1 = m_xctxt.getDTM(nodeHandle);
							  Node node1 = dtm1.getNode(nodeHandle);
							  							  
							  NodeList childNodes = node1.getChildNodes();
							  boolean isComplexContent = false;
							  
							  for (int idx = 0; idx < childNodes.getLength(); idx++) {
								  Node childNode = childNodes.item(idx);
								  
								  if (childNode.getNodeType() == Node.ELEMENT_NODE) {
									  isComplexContent = true;
									  
									  break;
								  }
							  }
							  
							  if (!isComplexContent) {
								  NamedNodeMap attrNodes = node1.getAttributes();							  
								  
								  for (int idx = 0; idx < attrNodes.getLength(); idx++) {
									  Node attrNode = attrNodes.item(idx);
									  java.lang.String nodeNameStr = attrNode.getNodeName();									
									  
									  if (!"xmlns".equals(nodeNameStr)) {
										  isComplexContent = true;
										  
										  break;
									  }
								  }
							  }
							  
							  if (isComplexContent) {
								  isInstanceOf = false;
								  
								  break;
							  }
							  else {
								  dtmIter1.reset();
							  }
							  
							  java.lang.String dataTypeLocalName = seqTypeKindTest.getDataTypeLocalName();
							  
							  ElemTemplateElement elemTemplateElement = (ElemTemplateElement)m_xctxt.getNamespaceContext();
							  List<XMLNSDecl> prefixTable = null;
							  
							  if (elemTemplateElement != null) {
								  prefixTable = (List<XMLNSDecl>)elemTemplateElement.getPrefixTable();
							  }
							  
							  java.lang.String xmlSchemaNsPrefix = XslTransformEvaluationHelper.getPrefixFromNsUri(XMLConstants.
									                                                                                   W3C_XML_SCHEMA_NS_URI, prefixTable);
				              
							  java.lang.String xpathConstructorFuncExprStr = null;
							  
							  if (xmlSchemaNsPrefix != null) {
								  xpathConstructorFuncExprStr = xmlSchemaNsPrefix + ":" + dataTypeLocalName + "('" + node.str() + "')";
								  xpathConstructorFuncExprStr += " instance of " + xmlSchemaNsPrefix + ":" + dataTypeLocalName;
							  }
							  else {
								  xpathConstructorFuncExprStr = "xs:" + dataTypeLocalName + "('" + node.str() + "')";
								  xpathConstructorFuncExprStr += " instance of xs:" + dataTypeLocalName; 
							  }
							  
							  XPath xpath = new XPath(xpathConstructorFuncExprStr, m_xctxt.getSAXLocator(), m_xctxt.getNamespaceContext(), 
                                      																 XPath.SELECT, null);
							  XObject xObj = null;
							  
							  try {
							     xObj = xpath.executeInstanceOf(m_xctxt, DTM.NULL, null);
							     isInstanceOf = ((xObj.bool() == true) ? true : false);
							  }
							  catch (TransformerException ex) {
								  isInstanceOf = false;
								  
								  break;
							  }
							  
							  if (isInstanceOf) {
								 nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
							  }
							  else {
								 break; 
							  }
						  }
						  else {
							  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
						  }
					  }
					  else if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.SCHEMA_ELEMENT_KIND) && (nodeName.equals(elemNodeKindTestNodeName)) 
                              																	&& (XPathSequenceTypeSupport.isTwoXmlNamespaceValuesEqual(nodeNsUri, 
                              																				seqTypeKindTest.getNodeNsUri()))) {
						  XSModel xsModel = null;
						  
						  if (m_stylesheetRoot != null) {
						     xsModel = m_stylesheetRoot.getXsModel();
						  }
						  
						  if (xsModel != null) {
							  XSElementDeclaration elemDecl = xsModel.getElementDeclaration(elemNodeKindTestNodeName, seqTypeKindTest.getNodeNsUri());
							  
							  if (elemDecl != null) {
								 nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
							  }
							  else {
								 /**
								  * When an XML input document has been validated with a schema but the schema
								  * doesn't have a global element declaration for this element node, we
								  * produce 'instance of' result as false, instead of emitting an XPath
								  * dynamic error.    
								  */
								 isInstanceOf = false;
								 
								 break; 
							  }
						  }
						  else {
							  // When an XML input document has not been validated with a schema, we produce 
							  // 'instance of' result as false, instead of emitting an XPath dynamic error.
							  isInstanceOf = false;
							  
							  break; 
						  }
					  }
					  else if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.NODE_KIND) || 
							   (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
						  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
					  }
				  }
				  else {					  
					  int nodeHandle = xmlNodeCursorImpl.asNode(m_xctxt);
					  
					  DTM dtm2 = m_xctxt.getDTM(nodeHandle);
					  
					  java.lang.String nodeName2 = dtm2.getNodeName(nodeHandle);
					  
					  int childNode = dtm2.getFirstChild(nodeHandle);
					  int childNode2 = DTM.NULL;
					  
					  if (childNode != DTM.NULL) {
						  childNode2 = dtm2.getFirstChild(childNode);
					  }

					  java.lang.String strValue = xmlNodeCursorImpl.str();
					  
					  int xsBuiltInSeqType = seqTypeData.getBuiltInSequenceType();
					  
					  try {
						  if ((childNode != DTM.NULL) && (childNode2 == DTM.NULL) && StringUtil.isXdmNodeShallowSynthetic(nodeName2)) {
							  if ((xsBuiltInSeqType == XPathSequenceTypeSupport.XS_ANY_URI) && ((new AnyURIDV()).getActualValue(strValue, null) != null)) {						  
								  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));
							  }
						  }
						  else {
							  isInstanceOf = false;

							  break;
						  }
					  }
					  catch (InvalidDatatypeValueException ex) {
						  isInstanceOf = false;

						  break;
					  }
				  }
			  }
			  else if (nodeType == DTM.ATTRIBUTE_NODE) {				  
				  if (seqTypeKindTest != null) {
					  java.lang.String attrNodeKindTestNodeName = seqTypeKindTest.getNodeLocalName();
					  
					  if (attrNodeKindTestNodeName == null || "".equals(attrNodeKindTestNodeName) || 
							                                                                     XPathSequenceTypeSupport.STAR.equals(attrNodeKindTestNodeName)) {
						  attrNodeKindTestNodeName = nodeName;  
					  }

					  if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ATTRIBUTE_KIND) && (nodeName.equals(attrNodeKindTestNodeName)) 
																						  && (XPathSequenceTypeSupport.isTwoXmlNamespaceValuesEqual(
																								  nodeNsUri, seqTypeKindTest.getNodeNsUri()))) {
						  XSTypeDefinition xsTypeDefn = seqTypeData.getXsTypeDefinition();
						  if (xsTypeDefn != null) {
							  if (xsTypeDefn instanceof XSSimpleType) {
								  XSSimpleTypeDecl xsSimpleTypeDecl = (XSSimpleTypeDecl)xsTypeDefn;
								  XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, dtmIter.getDTMManager());
								  
								  try {
								      xsSimpleTypeDecl.validate(node.str(), null, null);
								      nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));
								  }
								  catch (InvalidDatatypeValueException ex) {
									  isInstanceOf = false;
									  
									  break;
								  }
							  }
							  else {
								  isInstanceOf = false;
								  
								  break; 
							  }
						  }
						  else if (XMLConstants.W3C_XML_SCHEMA_NS_URI.equals(seqTypeKindTest.getDataTypeNsUri())) {
                              XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, dtmIter.getDTMManager());							  
							  java.lang.String dataTypeLocalName = seqTypeKindTest.getDataTypeLocalName();
							  java.lang.String xpathConstructorFuncExprStr = "xs:" + dataTypeLocalName + "('" + node.str() + "')";
							  xpathConstructorFuncExprStr += " instance of xs:" + dataTypeLocalName; 							  
							  XPath xpath = new XPath(xpathConstructorFuncExprStr, m_xctxt.getSAXLocator(), m_xctxt.getNamespaceContext(), 
                                      																 XPath.SELECT, null);
							  XObject xObj = null;
							  
							  try {
							     xObj = xpath.executeInstanceOf(m_xctxt, DTM.NULL, null);
							     isInstanceOf = ((xObj.bool() == true) ? true : false);
							  }
							  catch (TransformerException ex) {
								  isInstanceOf = false;
								  
								  break;
							  }
							  
							  if (isInstanceOf) {
								  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
							  }
							  else {
								 break; 
							  } 
						  }
						  else {
						      nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));
						  }
					  }
					  else if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.SCHEMA_ATTRIBUTE_KIND) && (nodeName.equals(attrNodeKindTestNodeName)) 
																								  && (XPathSequenceTypeSupport.isTwoXmlNamespaceValuesEqual(
																										  nodeNsUri, seqTypeKindTest.getNodeNsUri()))) {
						  XSModel xsModel = null;
						  
						  if (m_stylesheetRoot != null) {
						     xsModel = m_stylesheetRoot.getXsModel();
						  }
						  
						  if (xsModel != null) {
							  XSAttributeDeclaration attrDecl = xsModel.getAttributeDeclaration(attrNodeKindTestNodeName, seqTypeKindTest.getNodeNsUri());
							  
							  if (attrDecl != null) {
								 nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
							  }
							  else {
                                 /**
                                  * When an XML input document has been validated with a schema but the schema
                                  * doesn't have a global attribute declaration for this attribute node, we
                                  * produce 'instance of' result as false, instead of emitting an XPath
                                  * dynamic error.
                                  */
								  
								 isInstanceOf = false;
								 
								 break; 
							  }
						  }
						  else {
							  // When an XML input document has not been validated with a schema, we produce 
							  // 'instance of' result as false, instead of emitting an XPath dynamic error.   
							  isInstanceOf = false;
							  
							  break; 
						  }
					  }
					  else if ((seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.NODE_KIND) || 
							                                                                       (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.ITEM_KIND)) {
						  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true));   
					  }   
				  }
				  else {
					  isInstanceOf = false;
					  
					  break;
				  } 
			  }
			  else if (nodeType == DTM.TEXT_NODE) {				  
				  if (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.TEXT_KIND) {
					  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
				  }
			  }
			  else if (nodeType == DTM.NAMESPACE_NODE) {				  
				  if (seqTypeKindTest.getKindVal() == XPathSequenceTypeSupport.NAMESPACE_KIND) {
					  nodeSetSequenceTypeResultList.add(Boolean.valueOf(true)); 
				  }
			  }
		  }

		  if (nodeSetSequenceTypeResultList.size() > 0 && (nodeSetSequenceTypeResultList.size() == nodeSetLen)) {
			  isInstanceOf = true; 
		  }
	  }
	  
	  return isInstanceOf;
  }
  
  /**
   * Method definition, to check whether, an xdm sequence object is
   * an instance of the specified xdm sequence type.
   * 
   * @param resultSeq								The supplied xdm sequence
   * @param seqTypeData                             The supplied xdm sequence 
   *                                                type information.
   * @return                                        Boolean value true or false
   * @throws ParserConfigurationException
   * @throws SAXException
   * @throws IOException
   * @throws TransformerException
   * @throws Exception
   */
  private boolean isSequenceInstanceOfType(ResultSequence resultSeq, XPathSequenceType seqTypeData) 
		                                                                            throws ParserConfigurationException, 
                                                                                           SAXException, IOException, 
                                                                                           TransformerException, Exception {
	  
	  boolean result = false;

	  int seqLen = resultSeq.size();

	  if ((seqLen == 0) && (seqTypeData.getItemTypeOccurrenceIndicator() == OccurrenceIndicator.ONE_OR_MANY)) {
		  result = false;  
	  }
	  else if ((seqLen > 0) && (seqTypeData.getBuiltInSequenceType() == XPathSequenceTypeSupport.EMPTY_SEQUENCE)) {
		  result = false;  
	  }
	  else if ((seqLen > 1) && (seqTypeData.getItemTypeOccurrenceIndicator() == OccurrenceIndicator.ZERO_OR_ONE)) {
		  result = false;
	  }

	  XPathSequenceType sequenceTypeDataNew = new XPathSequenceType();          
	  
	  if (seqTypeData.getSequenceTypeKindTest() != null) {
		  sequenceTypeDataNew.setSequenceTypeKindTest(seqTypeData.getSequenceTypeKindTest()); 
	  }
	  else {
		  sequenceTypeDataNew.setBuiltInSequenceType(seqTypeData.getBuiltInSequenceType()); 
	  }

	  boolean isInstanceOfOnSeqItem = true;

	  for (int idx = 0; idx < resultSeq.size(); idx++) {
		  XObject seqItem = (XObject)(resultSeq.item(idx));
		  
		  if (!isInstanceOf(seqItem, sequenceTypeDataNew)) {
			  isInstanceOfOnSeqItem = false;
			  
			  break;
		  }
	  }

	  result = isInstanceOfOnSeqItem;
	  
	  return result;
  }
  
  /**
   * Method definition, to checks whether, an xdm map conforms with 
   * the supplied sequence type.
   * 
   * @param xpathMap						The supplied xdm map object
   * @param seqTypeData						An xdm sequence type information
   * @return                                Boolean value true or false
   */
  private boolean isXdmMapConformsWithSeqType(XPathMap xpathMap, XPathSequenceType seqTypeData) {
	  
	  boolean result = false;
	  
	  XPathSequenceTypeMapTest sequenceTypeMapTest = seqTypeData.getSequenceTypeMapTest();
	  
	  if (sequenceTypeMapTest != null) {
		 if (sequenceTypeMapTest.isAnyMapTest()) {
		    result = true;
		 }
		 else {
			Map<XObject, XObject> nativeMap = xpathMap.getNativeMap();
			Set<Entry<XObject, XObject>> entrySet = nativeMap.entrySet();
			
			// We check below each of an xdm map items, with an expected type
			
			result = true;
			
			XPathSequenceType mapKeyTypeInfo = sequenceTypeMapTest.getKeySequenceTypeData();
			XPathSequenceType mapValueTypeInfo = sequenceTypeMapTest.getValueSequenceTypeData();
			
			Iterator<Entry<XObject, XObject>> iter1 = entrySet.iterator();
			while (iter1.hasNext()) {
			   Entry<XObject, XObject> entry = iter1.next();
			   XObject key1 = entry.getKey();
			   XObject value1 = entry.getValue();
			   
			   try {
				   XObject keyTypeCheckResult = XPathSequenceTypeSupport.castXdmValueToAnotherType(
						                                                                          key1, null, mapKeyTypeInfo, null);
				   if (keyTypeCheckResult == null) {             				
					   result = false;

					   break;
				   }

				   XObject valueTypeCheckResult = XPathSequenceTypeSupport.castXdmValueToAnotherType(
						                                                                            value1, null, mapValueTypeInfo, null);
				   if (valueTypeCheckResult == null) {             				
					   result = false;

					   break;
				   }
			   }
			   catch (TransformerException ex) {
				   result = false;

				   break; 
			   }
			}
		 }
	  }
	  
	  return result; 
  }
  
  /**
   * Method definition, to checks whether, an xdm array conforms with 
   * the supplied sequence type.
   * 
   * @param xpathArr						The supplied xdm array object
   * @param seqTypeData						An xdm sequence type information
   * @return                                Boolean value true or false
   */
  private boolean isXdmArrayConformsWithSeqType(XPathArray xpathArr, XPathSequenceType seqTypeData) {
	  
	  boolean result = false;
	  
	  XPathSequenceTypeArrayTest sequenceTypeArrayTest = seqTypeData.getSequenceTypeArrayTest();
	  
	  if (sequenceTypeArrayTest != null) {
		  if (sequenceTypeArrayTest.isAnyArrayTest()) {
			  result = true;
		  }
		  else {
			  List<XObject> nativeArr = xpathArr.getNativeArray();
			  Iterator<XObject> arrIter = nativeArr.iterator();
			  
			  // We check below each of array items, with an expected type
			  
			  result = true;
			  
			  XPathSequenceType arrayItemTypeInfo = sequenceTypeArrayTest.getArrayItemTypeInfo();
			  
			  while (arrIter.hasNext()) {
				  XObject arrItem = arrIter.next();
				  
				  if (arrItem instanceof ResultSequence) {
					  arrItem = ((ResultSequence)arrItem).item(0);
				  }				  
				  				  
				  try {
					  XObject arrayItemTypeCheckResult = XPathSequenceTypeSupport.castXdmValueToAnotherType(
							                                                                          arrItem, null, arrayItemTypeInfo, null);
					  if (arrayItemTypeCheckResult == null) {             				
						  result = false;
						  
						  break;
					  }
				  }
				  catch (TransformerException ex) {
					  result = false;
					  
					  break; 
				  }
			  } 	
		  }
	  }
	  
	  return result;
	  
  }
  
  /**
   * Method definition, to check whether the supplied
   * integer value representing an xdm sequence length,
   * conforms to an xdm empty sequence, or not.
   * 
   * @param size1                The supplied xdm sequence
   *                             size value.
   * @return                     An xdm item representing boolean
   *                             value true, or false.
   */
  private XObject xdmTypeEmptySequenceCheck(int size1) {
	  
	  XObject result = null;

	  if (size1 == 0) {
		  result = XBoolean.S_TRUE;
	  }
	  else {
		  result = XBoolean.S_FALSE;
	  }

	  return result;
  }
  
  /**
   * Method definition, to XSL transform an ElemFunctionItem object instance
   * to an XPath inline function expression object. 
   * 
   * @param elemFunctionItem                  The supplied ElemFunctionItem object
   * @param xmlNsPrefixResolver               XML namespace PrefixResolver object
   * @param xctxt                             An XPath context object
   * @return                                  An XPath inline function expression 
   *                                          object.
   * @throws TransformerException
   */
  private XObject xslTrfElemFunctionItemToInlineFuncExpr(XPath3FunctionItem elemFunctionItem, PrefixResolver xmlNsPrefixResolver, 
		                                                                                    XPathContext xctxt) throws TransformerException {
	  
	  XObject result = null;

	  java.lang.String xpathInlineFuncDefnStr = "function(";

	  ElemFunction elemFunction = elemFunctionItem.getElemFunction();
	  ElemTemplateElement elemTemplateElement = elemFunction.getFirstChildElem();

	  int paramCount = 0;

	  while (elemTemplateElement != null) {
		  if (elemTemplateElement instanceof ElemParam) {
			  paramCount++; 

			  ElemParam elemParam = (ElemParam)elemTemplateElement;
			  java.lang.String paramAsStr = elemParam.getAs();

			  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr + "$a" + paramCount + " as " + paramAsStr + ",";
		  }

		  elemTemplateElement = elemTemplateElement.getNextSiblingElem();
	  }

	  if (xpathInlineFuncDefnStr.endsWith(",")) {
		  int strLength1 = xpathInlineFuncDefnStr.length();
		  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr.substring(0, strLength1 - 1);
		  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr + ")";
	  }
	  else {
		  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr + ")"; 
	  }

	  java.lang.String funcReturnTypeAsStr = elemFunction.getAs();

	  if (funcReturnTypeAsStr != null) {
		  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr + " as " + funcReturnTypeAsStr; 
	  }

	  xpathInlineFuncDefnStr = xpathInlineFuncDefnStr + " { 'no_op' }";

	  XPath xpathObj = new XPath(xpathInlineFuncDefnStr, this, xmlNsPrefixResolver, XPath.SELECT, null);

	  result = xpathObj.execute(xctxt, DTM.NULL, xmlNsPrefixResolver);

	  return result;
   }
  
   /**
    * Method definition, to check whether the supplied XPathNamedFunctionReference
    * object instance, conforms to the supplied XPath sequence type object instance. 
    * 
    * @param xpathNamedFunctionReference              The supplied, XPath named function
    *                                                 reference object instance.
    * @param nsPrefixTable                            An XML namespace prefix table
    * @param xmlNsPrefixResolver                      An XML namespace prefix resolver object
    * @param seqTypedData                             An XPath sequence type data object, corresponding
    *                                                 to XPath 'instance of' second operand.
    * @param xctxt                                    An XPath context object
    * @return                                         An xdm true or false result
    * @throws TransformerException
    */
   public static XObject xslInstanceOfCheckNamedFuncRef(XPath3NamedFunctionReference xpathNamedFunctionReference,
		                                                List<XMLNSDecl> nsPrefixTable, PrefixResolver xmlNsPrefixResolver, 
		                                                XPathSequenceType seqTypedData, XPathContext xctxt) throws TransformerException {
	
	   XObject result = XBoolean.S_FALSE;

	   java.lang.String funcLocalName = xpathNamedFunctionReference.getFuncLocalName();
	   java.lang.String funcNamespace = xpathNamedFunctionReference.getFuncNamespace();
	   
	   QName qNameExpected = new QName(funcNamespace, funcLocalName);

	   Short arity = xpathNamedFunctionReference.getRuntimeArity();
	   int fnConcatArity = xpathNamedFunctionReference.getFnConcatRuntimeArity();
	   
	   final int runTimeArity = (fnConcatArity != 0) ? fnConcatArity : arity;

	   XPathSequenceTypeFunctionTest seqTypeFuncTest = seqTypedData.getSequenceTypeFunctionTest();

	   if (seqTypeFuncTest != null) {
		   if (seqTypeFuncTest.isAnyFunctionTest()) {
			   result = XBoolean.S_TRUE;
		   }
		   else if ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(funcNamespace) ||
				    (XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(funcNamespace) ||
				    (XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(funcNamespace) ||    			  
				    (XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(funcNamespace)) {

			   int funcTok = XPathParser.getFunctionToken(funcLocalName, funcNamespace);

			   if (funcTok >= 0) {
				   FunctionTable funcTable = new FunctionTable();
				   Function function = funcTable.getFunction(funcTok);

				   Short[] arityArr = function.getArity();							

				   boolean funcRefAritySpecOk = false;				     

				   if (arityArr != null) {										
					   for (int idx2 = 0; idx2 < arityArr.length; idx2++) {
						   short definedArity = arityArr[idx2];

						   if (runTimeArity == definedArity) {
							   funcRefAritySpecOk = true;

							   break;
						   }
					   }
				   }
				   else {
					   int minArity = function.getMinArity();
					   int maxArity = function.getMaxArity();

					   if ((runTimeArity >= minArity) && (runTimeArity <= maxArity)) {
						   funcRefAritySpecOk = true;
					   }
				   }

				   if (funcRefAritySpecOk) {
					   java.lang.String xdmSeqTypeStr2 = seqTypeFuncTest.getTypedFunctionTestReturnType();
					   List<java.lang.String> funcParamSpecList = seqTypeFuncTest.getTypedFunctionTestParamSpecList();

					   int arity2 = 0;

					   if (funcParamSpecList != null) {
						   arity2 = funcParamSpecList.size();  
					   }

					   if (xdmSeqTypeStr2 != null) {
						   java.lang.String xdmExpectedSeqTypeStr = function.getReturnSeqTypeStr();
						   xdmSeqTypeStr2 = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xdmSeqTypeStr2, nsPrefixTable);

						   XPath xpathObj1 = new XPath(xdmExpectedSeqTypeStr, null, xctxt.getNamespaceContext(), XPath.SELECT, null, true);
						   XPath xpathObj2 = new XPath(xdmSeqTypeStr2, null, xctxt.getNamespaceContext(), XPath.SELECT, null, true);

						   XPathSequenceType xpathSequenceType1 = (XPathSequenceType)(xpathObj1.execute(xctxt, DTM.NULL, xmlNsPrefixResolver));
						   XPathSequenceType xpathSequenceType2 = (XPathSequenceType)(xpathObj2.execute(xctxt, DTM.NULL, xmlNsPrefixResolver));

						   if (xpathSequenceType1.equal(xpathSequenceType2)) {
							   if (runTimeArity == arity2) {								   
								   if (arity2 == 1 && (function instanceof FunctionOneArg)) {
									  java.lang.String xpathExprStr = funcParamSpecList.get(0);
									  java.lang.String xpathArgTypeStr = ((FunctionOneArg)function).getArgSeqTypeStr();
									  
									  if (xpathExprStr.equals(xpathArgTypeStr)) {
										 result = XBoolean.S_TRUE; 
									  }
									  else {
										  XPath xpathObj_a = new XPath(xpathExprStr, null, xctxt.getNamespaceContext(), XPath.SELECT, null, true);
										  XPath xpathObj_b = new XPath(xpathArgTypeStr, null, xctxt.getNamespaceContext(), XPath.SELECT, null, true);

										  XPathSequenceType xpathSequenceType_a = (XPathSequenceType)(xpathObj_a.execute(xctxt, DTM.NULL, xmlNsPrefixResolver));
										  XPathSequenceType xpathSequenceType_b = (XPathSequenceType)(xpathObj_b.execute(xctxt, DTM.NULL, xmlNsPrefixResolver));

										  if (xpathSequenceType_a.equal(xpathSequenceType_b)) {
											  result = XBoolean.S_TRUE; 
										  }
										  else {
											  result = XBoolean.S_FALSE;
										  }
									  }
								   }								   
								   else {
								      result = XBoolean.S_TRUE;
								   }
							   }
							   else {
								   result = XBoolean.S_FALSE;
							   }
						   }
						   else {
						       result = XBoolean.S_FALSE;
						   }
					   }
				   }
				   else {
					   throw new TransformerException("XPST0017 : An XPath 3.1 function Q{" + funcNamespace + "}" 
							                                                                + funcLocalName + "#" + runTimeArity + " is not defined."); 
				   }
			   }
		   }
		   else if (xpathNamedFunctionReference.getXslStylesheetFunction() != null) {
			   ElemFunction elemFunction = xpathNamedFunctionReference.getXslStylesheetFunction();			   
			   QName qName = elemFunction.getName();
			   
			   if (qName.equals(qNameExpected) && (elemFunction.getArity() == runTimeArity)) {
				   result = XBoolean.S_TRUE;
			   }
			   else {
				   result = XBoolean.S_FALSE;
			   }
		   }
	   }

	   return result;
   }
  
}
