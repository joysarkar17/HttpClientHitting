package com.erevmax.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RequestWrapper {

    @JsonProperty("rq_info")
    private ShopRequestInfo rqInfo;

    public ShopRequestInfo getRqInfo() {
        return rqInfo;
    }

    public void setRqInfo(ShopRequestInfo rqInfo) {
        this.rqInfo = rqInfo;
    }
}