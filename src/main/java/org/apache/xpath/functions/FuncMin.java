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
package org.apache.xpath.functions;

import java.math.BigDecimal;
import java.math.BigInteger;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xpath.XPathContext;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XBoolean;
import org.apache.xpath.objects.XBooleanStatic;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XString;
import org.apache.xpath.res.XPATHErrorResources;

import xml.xpath31.processor.types.XSAnyURI;
import xml.xpath31.processor.types.XSBoolean;
import xml.xpath31.processor.types.XSDate;
import xml.xpath31.processor.types.XSDateTime;
import xml.xpath31.processor.types.XSDayTimeDuration;
import xml.xpath31.processor.types.XSDecimal;
import xml.xpath31.processor.types.XSDouble;
import xml.xpath31.processor.types.XSFloat;
import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSString;
import xml.xpath31.processor.types.XSUntypedAtomic;
import xml.xpath31.processor.types.XSYearMonthDuration;

/**
 * Implementation of an XPath 3.1 function fn:min.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncMin extends XPath3FuncArithmeticImpl
{

	private static final long serialVersionUID = 3366369283941946933L;

	/**
	 * Class constructor.
	 */
	public FuncMin() {
		m_arity = new Short[] { 1, 2 };
		m_is_max_calc = false;
	}

	/**
	 * The number of arguments provided to the fn:min function 
	 * call.
	 */
	private int m_num_args = 0;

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

		/**
		 * An xdm sequence, that shall contain the supplied
		 * input sequence values by converting them to suitable 
		 * compatible types.
		 */
		ResultSequence seqNew1 = new ResultSequence();

		XObject xObj0 = getFunctionArgEffectiveValue(m_arg0, xctxt);
		
		int doubleItemCount = 0;
		int floatItemCount = 0;
		int decimalItemCount = 0;
		int integerItemCount = 0;
		
		int strItemCount = 0;
		
		int xsDateItemCount = 0;
		
		int xsYearMonthDurationItemCount = 0;
		int xsDayTimeDurationItemCount = 0;
		
		int xsDateTimeItemCount = 0;
		
		int xsBooleanItemCount = 0;
		
		if (!((xObj0 instanceof XMLNodeCursorImpl) || (xObj0 instanceof ResultSequence) 
				                                   || (xObj0 instanceof XPathArray))) {
		   ResultSequence rSeq = new ResultSequence();
		   rSeq.add(xObj0);
		   
		   xObj0 = rSeq; 
		}
		
		if (xObj0 instanceof XPathArray) {
			/**
			 * Finding XPath 3.1 function fn:min result on 
			 * xdm array is possible, similarly as for xdm 
			 * sequence.
			 */

			xObj0 = ((XPathArray)xObj0).atomize();	
		}

		if (xObj0 instanceof XMLNodeCursorImpl) {
			// Cast an xdm node's string value to xs:double
			
			XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xObj0;
			DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();

			int nextNode = DTM.NULL;

			while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {       
				XMLNodeCursorImpl xdmNode = new XMLNodeCursorImpl(nextNode, xctxt);
				String nodeStrVal = xdmNode.str();
				
				try {
					seqNew1.add(new XSDouble((Double.valueOf(nodeStrVal)).doubleValue()));
					
					doubleItemCount++;
				}
				catch (NumberFormatException ex) {
					throw new TransformerException("FORG0006 : An XPath 3.1 function 'min' evaluation, cannot "
							                                                                                  + "cast the supplied xdm node item's "
							                                                                                  + "string value to schema type 'double'.", srcLocator); 
				}
			}
		}
		else if (xObj0 instanceof ResultSequence) {
			ResultSequence rSeq = (ResultSequence)xObj0;

			int size1 = rSeq.size();
			
			if (size1 == 0) {
			   result = new ResultSequence();
			   
			   return result;
			}

			for (int idx = 0; idx < size1; idx++) {
				XObject xObj1 = rSeq.item(idx);
				
				if (xObj1 instanceof XNumber) {
					xObj1 = XslTransformEvaluationHelper.getXNumberNormalizedValue((XNumber)xObj1);
				}
				
				if (xObj1 instanceof XSUntypedAtomic) {
					XSDouble xsDouble = null;
					
					try {
					    xsDouble = new XSDouble(((XSUntypedAtomic)xObj1).stringValue());
					}
					catch (TransformerException ex) {
						throw new TransformerException("FORG0001 : An XPath 3.1 function 'min' evaluation, cannot "
                                                                                                                  + "cast the supplied xdm 'untypedAtomic' "
                                                                                                                  + "value to schema type 'double'.", srcLocator);
					}
					
					if (size1 == 1) {
					   result = xsDouble;
					   
					   return result;
					}					
					else if (xsDouble.nan()) {
						result = xsDouble;
						   
						return result;
					}
															
					ResultSequence rSeqTemp = new ResultSequence(); 
					
					int size2 = seqNew1.size();
					
					for (int idx2 = 0; idx2 < size2; idx2++) {
					   XObject xObj = seqNew1.item(idx2);
					   String str1 = XslTransformEvaluationHelper.getStrVal(xObj);
					   XSDouble xsDouble2 = new XSDouble(str1);
					   
					   rSeqTemp.add(xsDouble2);
					}
					
					seqNew1 = rSeqTemp; 
										
					seqNew1.add(xsDouble);
					
					doubleItemCount = (size2 + 1);
					
					floatItemCount = 0;
					integerItemCount = 0;
					decimalItemCount = 0;
				}				
				else if ((xObj1 instanceof XSString) || (xObj1 instanceof XString) 
						                             || (xObj1 instanceof XSAnyURI)) {
					String str1 = XslTransformEvaluationHelper.getStrVal(xObj1);					
					XSString xsString = new XSString(str1);
					
					seqNew1.add(xsString);
					
					strItemCount++;
				}				
				else if (xObj1 instanceof XNumber) {
					double dbl = ((XNumber)xObj1).num();
					
					XSDouble xsDouble = new XSDouble(dbl);
					
					if (size1 == 1) {
						result = xsDouble;

						return result;
					}
					
					seqNew1.add(xsDouble);
															
					if (floatItemCount > 0) {
					   doubleItemCount = (floatItemCount + 1);
					   floatItemCount = 0;
					}
					else {
					   doubleItemCount++;
					}
				}
				else if (xObj1 instanceof XSFloat) {
					XSFloat xsFloat = (XSFloat)xObj1;
					
					if (size1 == 1) {
						result = xsFloat;

						return result;
					}
					
					if ((integerItemCount > 0) || (decimalItemCount > 0)) {
					   int size2 = seqNew1.size();
					   
					   ResultSequence tempSeq1 = new ResultSequence(); 
					   
					   for (int idx2 = 0; idx2 < size2; idx2++) {
						  XObject xObj = seqNew1.item(idx2);
						  String str1 = XslTransformEvaluationHelper.getStrVal(xObj);
						  XSFloat xsFloat2 = new XSFloat(str1);
						  
						  tempSeq1.add(xsFloat2);
					   }
					   
					   seqNew1 = tempSeq1;
					   seqNew1.add(xsFloat);
					   
					   floatItemCount = (size2 + 1);
					   integerItemCount = 0;
					   decimalItemCount = 0;
					}					
					else if (doubleItemCount > 0) {					   
					   double dbl = (double)(xsFloat.floatValue());
					   
					   seqNew1.add(new XSDouble(dbl));
					   
					   doubleItemCount++;
					}					
					else {
					   boolean isDouble1 = false;	
						
					   for (int idx2 = (idx + 1); idx2 < size1; idx2++) {
						  if (rSeq.item(idx2) instanceof XSDouble) {
							 isDouble1 = true;
							 
							 break;
						  }
					   }
					
					   if (isDouble1) {
						  float flt = xsFloat.floatValue();
						  seqNew1.add(new XSDouble(flt));
						   
						  doubleItemCount = (floatItemCount + 1);
						  floatItemCount = 0;
					   }
					   else {
						  seqNew1.add(xsFloat);
						  
						  floatItemCount++;
					   }					   					   
					}
				}
                else if (xObj1 instanceof XSDouble) {
                	XSDouble xsDouble = (XSDouble)xObj1;
                	
                	if (size1 == 1) {
						result = xsDouble;

						return result;
					}
                	
                	ResultSequence rSeqTemp = new ResultSequence();
                	
                	int size2 = seqNew1.size();
                	
                	for (int idx2 = 0; idx2 < size2; idx2++) {
                	   XObject xObj_a = seqNew1.item(idx2);
                	   String str1 = XslTransformEvaluationHelper.getStrVal(xObj_a);
                	   
                	   rSeqTemp.add(new XSDouble(str1));
                	}
                	
                	seqNew1 = rSeqTemp; 
                	
                	seqNew1.add(xsDouble);
                	
                	if (floatItemCount > 0) {
 					   doubleItemCount = (floatItemCount + 1);
 					   floatItemCount = 0;
 					}
                	else if (integerItemCount > 0) {
                	   doubleItemCount = (integerItemCount + 1);
                	   integerItemCount = 0;
                	}
                	else if (decimalItemCount > 0) {
                 	   doubleItemCount = (decimalItemCount + 1);
                 	   decimalItemCount = 0;
                 	}
 					else {
 					   doubleItemCount++;
 					}
				}
                else if (xObj1 instanceof XSInteger) {
                	XSInteger xsInteger = (XSInteger)xObj1;
                	
                	if (size1 == 1) {
						result = xsInteger;

						return result;
					}
                	                	                	
                    if (doubleItemCount > 0) {
                    	double dbl = xsInteger.doubleValue();
                    	seqNew1.add(new XSDouble(dbl));
                    	
                    	integerItemCount = 0;
                    	floatItemCount = 0;
                    	
                    	doubleItemCount++;
                	}
                    else if (floatItemCount > 0) {
                    	float flt = (float)(xsInteger.doubleValue());
                    	seqNew1.add(new XSFloat(flt));
                    	
                		integerItemCount = 0;
                		doubleItemCount = 0;
                		
                		floatItemCount++;
                	}
                    else if (decimalItemCount > 0) {
                    	BigInteger bigInteger = xsInteger.intValue();
                    	BigDecimal bigDecimal = new BigDecimal(bigInteger);
                    	XSDecimal xsDecimal = new XSDecimal(bigDecimal);                    	
                    	
                    	seqNew1.add(xsDecimal);
                    	
                    	integerItemCount = 0;
                		doubleItemCount = 0;
                		floatItemCount = 0;
                		
                		decimalItemCount++;
                    }
                    else {                	                    	    
                	    seqNew1.add(xsInteger);
                		
                	    integerItemCount++;
                	}
                }
				else if (xObj1 instanceof XSDecimal) {										
					XSDecimal xsDecimal = (XSDecimal)xObj1;
					
					if (size1 == 1) {
						result = xsDecimal;

						return result;
					}
										
					double dbl = xsDecimal.doubleValue();
					
					if ((decimalItemCount == 0) && (doubleItemCount == 0) && 
							                                             (floatItemCount == 0) && (integerItemCount == 0)) {						
					    seqNew1.add(xsDecimal);					   
					    
					    decimalItemCount++;
					    
					    floatItemCount = 0;
					    doubleItemCount = 0;
					    integerItemCount = 0;
					}
					else if (decimalItemCount > 0) {
                        seqNew1.add(xsDecimal);					   
					    
					    decimalItemCount++;
					}
					else if (doubleItemCount > 0) {						
						XSDouble xsDouble = new XSDouble(dbl);
					    seqNew1.add(xsDouble);
					   
					    doubleItemCount++;
					}					
					else if (floatItemCount > 0) {
						XSFloat xsFloat = new XSFloat((float)dbl);
					    seqNew1.add(xsFloat);
					   
					    floatItemCount++;
					}
					else if (integerItemCount > 0) {
						int size2 = seqNew1.size();
						
						ResultSequence rSeq2 = new ResultSequence(); 
						
						for (int idx2 = 0; idx2 < size2; idx2++) {
						   XSInteger xsInteger = (XSInteger)(seqNew1.item(idx2));
						   BigDecimal bigDecimal = new BigDecimal(xsInteger.intValue());
						   rSeq2.add(new XSDecimal(bigDecimal));
						}
						
						seqNew1 = rSeq2;
						
						decimalItemCount = (integerItemCount + 1);
						integerItemCount = 0;
					}
				}
				else if ((xObj1 instanceof XSBoolean) || (xObj1 instanceof XBooleanStatic) 
						                              || (xObj1 instanceof XBoolean)) {
					seqNew1.add(new XSBoolean(xObj1.bool()));

					xsBooleanItemCount++;
				}
				else if (xObj1 instanceof XSDate) {
					seqNew1.add((XSDate)xObj1);
					
					xsDateItemCount++;
				}
				else if (xObj1 instanceof XSYearMonthDuration) {
					seqNew1.add((XSYearMonthDuration)xObj1);
					
					xsYearMonthDurationItemCount++;
				}
				else if (xObj1 instanceof XSDayTimeDuration) {
					seqNew1.add((XSDayTimeDuration)xObj1);
					
					xsDayTimeDurationItemCount++;
				}
				else if (xObj1 instanceof XSDateTime) {
					seqNew1.add((XSDateTime)xObj1);
					
					xsDateTimeItemCount++;
				}
				else {
					throw new TransformerException("FORG0006 : An XPath 3.1 function 'min' evaluation, should be supplied with an "
																														          + "xdm sequence with compatible items, "
																														          + "like all schema type 'double', all "
																														          + "'string & anyURI', all 'date', all 'yearMonthDuration', "
																														          + "all 'dayTimeDuration' etc.", srcLocator);
				}
			}
		}

		if ((floatItemCount > 0) && (seqNew1.size() == floatItemCount)) {
			result = getMaxAndMinValueFromXSFloatSequence(seqNew1);
		}
		else if ((doubleItemCount > 0) && (seqNew1.size() == doubleItemCount)) {
			result = getMaxAndMinValueFromXSDoubleSequence(seqNew1);
		}
		else if ((integerItemCount > 0) && (seqNew1.size() == integerItemCount)) {
			result = getMaxAndMinValueFromXSIntegerSequence(seqNew1);
		}
		else if ((decimalItemCount > 0) && (seqNew1.size() == decimalItemCount)) {
			result = getMaxAndMinValueFromXSDecimalSequence(seqNew1);
		}
		else if ((strItemCount > 0) && (seqNew1.size() == strItemCount)) {
			String collationUri = getCollationUri(xctxt);

			result = getMaxAndMinValueFromXSStringSequence(seqNew1, collationUri, xctxt);
		}
		else if ((xsBooleanItemCount > 0) && (seqNew1.size() == xsBooleanItemCount)) {
			result = getMaxAndMinValueFromXSBooleanSequence(seqNew1);
		}
		else if ((xsDateItemCount > 0) && (seqNew1.size() == xsDateItemCount)) {
			result = getMaxAndMinValueFromXSDateSequence(seqNew1);
		}
		else if ((xsYearMonthDurationItemCount > 0) && (seqNew1.size() == xsYearMonthDurationItemCount)) {
			result = getMaxAndMinValueFromXSYearMonthDurationSequence(seqNew1);
		}
		else if ((xsDayTimeDurationItemCount > 0) && (seqNew1.size() == xsDayTimeDurationItemCount)) {
			result = getMaxAndMinValueFromXSDayTimeDurationSequence(seqNew1);
		}
		else if ((xsDateTimeItemCount > 0) && (seqNew1.size() == xsDateTimeItemCount)) {
			result = getMaxAndMinValueFromXSDateTimeSequence(seqNew1);
		}
		else {				
			throw new TransformerException("FORG0006 : An XPath 3.1 function 'min' evaluation, should be supplied with an "
																														  + "xdm sequence with compatible items, "
																														  + "like all schema type 'double', all "
																														  + "'string & anyURI', all 'date', all 'yearMonthDuration', "
																														  + "all 'dayTimeDuration' etc.", srcLocator);  				
		}

		if (result == null) {			
			result = new ResultSequence(); 
		}

		return result;
	}

	/**
	 * Check that the number of arguments passed to this function is correct.
	 *
	 * @param argNum The number of arguments that is being passed to the function.
	 *
	 * @throws WrongNumberArgsException
	 */
	public void checkNumberArgs(int argNum) throws WrongNumberArgsException
	{				
		m_num_args = argNum;
	}

	/**
	 * Constructs and throws a WrongNumberArgException with the appropriate
	 * message for this function object.
	 *
	 * @throws WrongNumberArgsException
	 */
	protected void reportWrongNumberArgs() throws WrongNumberArgsException {
		throw new WrongNumberArgsException(XSLMessages.createXPATHMessage(
				                                                        XPATHErrorResources.ER_ONE_OR_TWO, null)); //"1 or 2"
	}
  
}
