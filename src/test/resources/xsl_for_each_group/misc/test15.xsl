<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:xs="http://www.w3.org/2001/XMLSchema" 
				exclude-result-prefixes="xs"
				version="3.0">
				
    <!-- Author: mukulg@apache.org -->  	
    
    <!-- An XSL 3 stylesheet, similar to W3C XSLT 3.0 test case "for-each-group-068".
   	     Written for Xalan-J xslt3 implementation regression test. -->			
				
    <xsl:output method="xml" indent="yes"/>    	
    
    <xsl:template match="/">
        <result>
			<xsl:variable name="groups1" as="element(group)*">
			    <xsl:for-each-group group-by="." select="
													   xs:float('1.0'), xs:float('1.01'),
													   xs:float( '1.01'), xs:float('1.0'), xs:float('1.0')">
				   <group type="float : {current-group() instance of xs:float*}"><xsl:value-of select="current-group()"/></group>
			    </xsl:for-each-group>
			</xsl:variable>
			<one><xsl:copy-of select="$groups1"/></one>
			<xsl:variable name="groups2" as="element(group)*">
			    <xsl:for-each-group group-by="." select="
													  xs:double('1.0'), xs:double('1.01'),
													  xs:double( '1.00000000001'), xs:double('1.0'), xs:double('1.0')">
				   <group type="double : {current-group() instance of xs:double*}"><xsl:value-of select="current-group()"/></group>
			    </xsl:for-each-group>
			</xsl:variable>
			<two><xsl:copy-of select="$groups2"/></two>
			<xsl:variable name="groups3" as="element(group)*">
			   <xsl:for-each-group group-by="." select="
													 xs:decimal('1.0'), xs:decimal('1.01'),
													 xs:decimal( '1.00000000001'), xs:decimal('1.0'), xs:decimal('1.0')">
				   <group type="decimal : {current-group() instance of xs:decimal*}"><xsl:value-of select="current-group()"/></group>
			   </xsl:for-each-group>
			</xsl:variable>
			<three><xsl:copy-of select="$groups3"/></three>
        </result>
     </xsl:template>
     
     <!--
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
     -->        
</xsl:stylesheet>