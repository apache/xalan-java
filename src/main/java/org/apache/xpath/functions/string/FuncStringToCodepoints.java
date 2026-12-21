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
package org.apache.xpath.functions.string;

import java.math.BigInteger;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xml.dtm.DTM;
import org.apache.xpath.XPathCollationSupport;
import org.apache.xpath.XPathContext;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.functions.FunctionDef1Arg;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathMap;

import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSNumericType;

/**
 * Implementation of an XPath 3.1 function fn:string-to-codepoints.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncStringToCodepoints extends FunctionDef1Arg
{

   private static final long serialVersionUID = -2509583274718320399L;
   
   /**
	* Class constructor.
	*/
   public FuncStringToCodepoints() {
	  m_arity = new Short[] { 1 };
	  m_arg_seq_type_str = "xs:string?";
	  m_return_seq_type_str = "xs:integer*";
   }

   /**
    * Evaluate the function. The function must return a valid object.
    * 
    * @param xctxt                        An XPath context object
    * @return                             A valid XObject
    *
    * @throws javax.xml.transform.TransformerException
    */
   public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException
   {
	   XObject result = null;
	   
	   SourceLocator srcLocator = xctxt.getSAXLocator();
	   
	   final int sourceNode = xctxt.getCurrentNode(); 
	   
	   if (m_arg0 == null) {
		  if ((xctxt.getXPath3ContextItem() == null) && (sourceNode == DTM.NULL)) {
			  throw new TransformerException("XPST0017 : An XPath 3.1 function 'string-to-codepoints' is supplied "
			  		                                                           + "with no arguments, and XPath context "
			  		                                                           + "item is absent.", srcLocator);   
		  }
	   }
	   
	   if (m_arg0 != null) {
		   XObject xObj0 = getFunctionArgEffectiveValue(m_arg0, xctxt);
		   
		   if ((xObj0 instanceof XNumber) || (xObj0 instanceof XSNumericType) || (xObj0 instanceof XPathMap)
				                                                              || (xObj0 instanceof XPathArray)
				                                                              || (m_arg0 instanceof XPathInlineFunction)
				                                                              || (m_arg0 instanceof XPath3NamedFunctionReference)) {
			   throw new TransformerException("XPTY0004 : An XPath 3.1 function 'string-to-codepoints' requires an "
			   		                                                                               + "argument of type string.", srcLocator);   
		   }
	   }

	   String inpStr = (getArg0AsString(xctxt)).toString();

	   XPathCollationSupport xPathCollationSupport = xctxt.getXPathCollationSupport();

	   int[] codePointsArr = xPathCollationSupport.getCodepointsFromString(inpStr);

	   ResultSequence rSeq = new ResultSequence();

	   for (int idx=0; idx < codePointsArr.length; idx++) {
		   long codepointVal = codePointsArr[idx]; 
		   
		   rSeq.add(new XSInteger(BigInteger.valueOf(codepointVal))); 
	   }

	   result = rSeq; 

	   return result;
    }
}
