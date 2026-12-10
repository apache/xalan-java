<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:xs="http://www.w3.org/2001/XMLSchema"
                xmlns:fn0="http://fn0"
                exclude-result-prefixes="#all"
                version="3.0">
                
    <!-- Author: mukulg@apache.org -->                  
				
    <!-- An XSL 3 stylesheet to, construct and traverse a binary 
         search tree (bst). An XSL stylesheet algorithm for this 
         use case has been discovered via web search. -->				

    <xsl:output method="xml" indent="yes"/>

    <xsl:template match="/">
        <!-- An xdm input sequence having xs:integer valued items, for 
		     which bst needs to be constructed. -->
        <xsl:variable name="seq1" select="(50, 30, 70, 20, 40, 60, 80)" as="xs:integer*"/>
        
        <!-- Construct bst -->
        <xsl:variable name="bst1" select="fold-left($seq1, (), fn0:bstInsert#2)" as="element(node)?"/>
        
        <bst>
           <xsl:sequence select="$bst1"/>
        </bst>
    </xsl:template>

    <!-- An XSL stylesheet function, to insert a node within the bst -->
    <xsl:function name="fn0:bstInsert" as="element(node)">
        <xsl:param name="bst1" as="element(node)?"/>
        <xsl:param name="val" as="xs:integer"/>

        <xsl:choose>
            <!-- Within the constructed bst, create a new leaf node -->
            <xsl:when test="empty($bst1)">
                <node value="{$val}">
                    <left/>
                    <right/>
                </node>
            </xsl:when>
            <!-- Value is smaller: recurse within the bst node's left child -->
            <xsl:when test="$val lt xs:integer($bst1/@value)">
                <node value="{$bst1/@value}">
                    <left>
                        <xsl:sequence select="fn0:bstInsert($bst1/left/node, $val)"/>
                    </left>
                    <xsl:sequence select="$bst1/right"/>
                </node>
            </xsl:when>
            <!-- Value is larger: recurse within the bst node's right child -->
            <xsl:when test="$val gt xs:integer($bst1/@value)">
                <node value="{$bst1/@value}">
                    <xsl:sequence select="$bst1/left"/>
                    <right>
                        <xsl:sequence select="fn0:bstInsert($bst1/right/node, $val)"/>
                    </right>
                </node>
            </xsl:when>
            <!-- Value already exists: ignore duplicate values and return unchanged -->
            <xsl:otherwise>
                <xsl:sequence select="$bst1"/>
            </xsl:otherwise>
        </xsl:choose>
    </xsl:function>
    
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
