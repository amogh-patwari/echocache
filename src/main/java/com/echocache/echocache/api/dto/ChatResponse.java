package com.echocache.echocache.api.dto;

public record ChatResponse (String answer , CacheSource source , long latencyMs  , String provider){

}

//data transfer object holding our output in a consistent manner with the constraints

