package com.example.productmgmt.javalearning;

import java.util.Arrays;
import java.util.List;

public class StreamLearning {


    public static void main(String[] args) {
        List<Integer> numbers = Arrays.asList(5,3,7,1,2);

       Integer result= numbers.stream().filter(n->n%2==1).sorted().map(m->m*2).reduce(0, (a,b)->a+b);
        System.out.println(result);
    }

}
